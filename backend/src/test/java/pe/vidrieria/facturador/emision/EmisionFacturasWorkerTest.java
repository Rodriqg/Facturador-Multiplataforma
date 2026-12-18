package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/// El 2026-12-18, con la emisión real recién encendida, una factura cuyos
/// importes no cuadraban con el XML hizo que `prepararDocumentos` lanzara. La
/// excepción subía hasta `procesar`, **antes** del bucle de envío, así que las
/// otras cinco facturas ya firmadas y en cola nunca salieron. Desde afuera
/// parecía que SUNAT no contestaba.
@SpringBootTest(properties={"facturador.jwt-secret=worker-tests-secret-that-is-longer-than-32-bytes",
        "facturador.admin-password=temporal-test-password"})
@Testcontainers(disabledWithoutDocker=true)
class EmisionFacturasWorkerTest {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:17")
            .withDatabaseName("facturador").withUsername("facturador").withPassword("facturador");
    @DynamicPropertySource static void base(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url",POSTGRES::getJdbcUrl);p.add("spring.datasource.username",POSTGRES::getUsername);
        p.add("spring.datasource.password",POSTGRES::getPassword);
    }

    @Autowired JdbcTemplate jdbc;
    UUID mala,buena;

    @BeforeEach void preparar() {
        jdbc.execute("TRUNCATE emision_documento,resumen_diario_venta,resumen_diario,venta_item,cuota,venta,cliente CASCADE");
        var ahora=java.time.OffsetDateTime.now(); UUID cliente=UUID.randomUUID();
        mala=UUID.randomUUID(); buena=UUID.randomUUID();
        jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,direccion,frecuente,activo,creado_en,actualizado_en) values(?,?,?,?,?,false,true,?,?)",
                cliente,"RUC","20111111111","Cliente Worker","Lima",ahora,ahora);
        insertar(mala,cliente,1);
        insertar(buena,cliente,2);
    }

    @Test void unaFacturaQueNoCuadraNoFrenaALasDemas() {
        var generador=mock(GeneradorXmlSunat.class);
        // La primera revienta como reventó en producción; la segunda está sana.
        when(generador.factura(any())).thenAnswer(llamada -> {
            GeneradorXmlSunat.Factura f=llamada.getArgument(0);
            if(f.correlativo()==1) throw new IllegalArgumentException(
                    "Los totales XML generados no coinciden con los importes fiscales");
            return "<Invoice/>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        });
        var firmador=mock(FirmadorXmlSunat.class);
        when(firmador.firmar(any())).thenAnswer(l -> l.getArgument(0));
        var worker=new EmisionFacturasWorker(jdbc,generador,firmador,mock(EmisionPort.class),
                mock(EmisionDocumentoService.class),"20000000001","EMPRESA DE PRUEBA");

        assertDoesNotThrow(worker::procesar,"una venta que no cuadra no puede tumbar el trabajo entero");

        Integer documentos=jdbc.queryForObject("select count(*) from emision_documento",Integer.class);
        assertEquals(1,documentos,"la factura sana tiene que quedar preparada igual");
        String archivo=jdbc.queryForObject("select nombre_archivo from emision_documento",String.class);
        assertTrue(archivo.contains("F001-2"),"quedó preparada la que no era: "+archivo);
    }

    /// Lo que de verdad dejó cinco facturas sin informar: el documento está en
    /// CONSULTANDO, `getStatusCdr` revienta —en el beta de SUNAT ese servicio no
    /// existe— y el reenvío nunca llega a correr, así que el documento vuelve a
    /// CONSULTANDO y da la vuelta otra vez, para siempre.
    @Test void siNoSePuedeConsultarElCdrElDocumentoEnConsultandoSeReenvia() {
        documentoEnConsultando(mala,1); documentoEnConsultando(buena,2);
        var emision=mock(EmisionPort.class);
        when(emision.consultarCdrDocumento(any()))
                .thenThrow(new EmisionTimeoutException("No se pudo consultar getStatusCdr antes del reintento",
                        new RuntimeException("org.apache.cxf.binding.soap.SoapFault: Internal Error")));
        when(emision.enviarFactura(any())).thenAnswer(llamada -> {
            EmisionPort.Documento d=llamada.getArgument(0);
            return new EmisionPort.Respuesta("0","La Factura numero F001-1, ha sido aceptada",null,
                    ("CDR de "+d.nombreArchivo()).getBytes(java.nio.charset.StandardCharsets.UTF_8),true);
        });
        var worker=new EmisionFacturasWorker(jdbc,mock(GeneradorXmlSunat.class),mock(FirmadorXmlSunat.class),
                emision,mock(EmisionDocumentoService.class),"20000000001","EMPRESA DE PRUEBA");

        worker.procesar();

        Integer sinCdr=jdbc.queryForObject("select count(*) from emision_documento where estado<>'ACEPTADA' or cdr is null",Integer.class);
        assertEquals(0,sinCdr,"una consulta de CDR que revienta no puede dejar el documento sin reenviar: "
                +jdbc.queryForList("select nombre_archivo,estado,cdr is not null as tiene_cdr from emision_documento"));
        verify(emision,times(2)).enviarFactura(any());
    }

    private void documentoEnConsultando(UUID ventaId,int correlativo) {
        jdbc.update("insert into emision_documento(venta_id,nombre_archivo,xml_firmado,estado,siguiente_intento) "
                        +"values(?,?,?,'CONSULTANDO',null)",
                ventaId,"20000000001-01-F001-"+correlativo+".xml",
                "<Invoice/>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private void insertar(UUID id,UUID cliente,int correlativo) {
        jdbc.update("insert into venta(id,tipo,estado,serie,correlativo,cliente_id,fecha_emision,forma_pago,usar_direccion,op_gravada,igv,total,contenido_hash,creado_en,actualizado_en) "
                        +"values(?,'FACTURA','NUMERADA','F001',?,?,current_date,'CONTADO','CLIENTE',?,?,?,?,now(),now())",
                id,correlativo,cliente,new BigDecimal("104.24"),new BigDecimal("18.76"),new BigDecimal("123.00"),"hash-"+correlativo);
        jdbc.update("insert into venta_item(venta_id,descripcion,unidad_sunat,cantidad,modo_precio,precio_unitario_con_igv,valor_unitario,importe_con_igv,valor_venta,igv) "
                        +"values(?,'Vidrio','UNIDAD',1,'UNITARIO',?,?,?,?,?)",
                id,new BigDecimal("123.000000"),new BigDecimal("104.2372881356"),
                new BigDecimal("123.00"),new BigDecimal("104.24"),new BigDecimal("18.76"));
    }
}
