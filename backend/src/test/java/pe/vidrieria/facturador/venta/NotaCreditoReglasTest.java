package pe.vidrieria.facturador.venta;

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
import pe.vidrieria.facturador.comun.ConflictoException;
import pe.vidrieria.facturador.comun.ReglaNegocioException;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/// Las reglas de la nota de crédito que viven en el servidor: el tope acumulado, sobre
/// qué se puede emitir y el cliente heredado. Contrato `modelo-datos.md` v0.4.0.
@SpringBootTest(properties={"facturador.jwt-secret=tests-secret-that-is-longer-than-32-bytes","facturador.admin-password=temporal-test-password"})
@Testcontainers(disabledWithoutDocker=true)
class NotaCreditoReglasTest {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:17")
            .withDatabaseName("facturador").withUsername("facturador").withPassword("facturador");
    @DynamicPropertySource static void db(DynamicPropertyRegistry r){
        r.add("spring.datasource.url",POSTGRES::getJdbcUrl);r.add("spring.datasource.username",POSTGRES::getUsername);
        r.add("spring.datasource.password",POSTGRES::getPassword);}

    @Autowired VentaService service; @Autowired JdbcTemplate jdbc;
    @Autowired org.springframework.context.ApplicationContext contexto;
    private UUID conRuc, conDni;

    @BeforeEach void preparar(){
        jdbc.execute("TRUNCATE venta_item,cuota,venta,cliente RESTART IDENTITY CASCADE");
        jdbc.update("update serie set ultimo_correlativo=0");
        conRuc=UUID.randomUUID(); conDni=UUID.randomUUID();
        jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,frecuente,activo,creado_en,actualizado_en) values(?,'RUC','20557912879','Empresa Cliente',false,true,now(),now())",conRuc);
        jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,frecuente,activo,creado_en,actualizado_en) values(?,'DNI','12345678','Persona Cliente',false,true,now(),now())",conDni);
    }

    // ---------- la factura real del contrato: 4 x 155.00 + 6 x 190.00 = 1760.00 ----------

    private UUID facturaAceptada(){
        UUID id=UUID.randomUUID();
        service.crear(new VentaNueva(id,"FACTURA",conRuc,"CONTADO",List.of(
                item("Vidrio 155",new BigDecimal("4"),new BigDecimal("155.00")),
                item("Vidrio 190",new BigDecimal("6"),new BigDecimal("190.00"))),null,"CLIENTE",null));
        jdbc.update("update venta set estado='ACEPTADA' where id=?",id);
        return id;
    }
    private UUID boletaNumerada(){
        UUID id=UUID.randomUUID();
        service.crear(new VentaNueva(id,"BOLETA",conDni,"CONTADO",
                List.of(item("Espejo",new BigDecimal("1"),new BigDecimal("123.00"))),null,"CLIENTE",null));
        return id;
    }
    private static VentaNueva.ItemNuevo item(String d,BigDecimal cantidad,BigDecimal precio){
        return new VentaNueva.ItemNuevo(null,d,"UNIDAD",null,null,cantidad,"UNITARIO",precio,null);
    }
    private NotaCreditoNueva nota(String motivo,BigDecimal cantidad,BigDecimal precio){
        return new NotaCreditoNueva(UUID.randomUUID(),motivo,"Motivo de prueba",
                List.of(item("Devolución",cantidad,precio)),null);
    }

    // ---------- los casos de cálculo del contrato ----------

    @Test void anulacionTotalDevuelveLosImportesDeLaFacturaCompleta(){
        var nota=service.crearNotaCredito(facturaAceptada(),new NotaCreditoNueva(UUID.randomUUID(),"01","Anulación",
                List.of(item("Vidrio 155",new BigDecimal("4"),new BigDecimal("155.00")),
                        item("Vidrio 190",new BigDecimal("6"),new BigDecimal("190.00"))),null));
        assertEquals("1491.52",nota.get("op_gravada"));
        assertEquals("268.48",nota.get("igv"));
        assertEquals("1760.00",nota.get("total"));
    }

    @Test void devolucionPorItemAcreditaSoloEseItem(){
        var nota=service.crearNotaCredito(facturaAceptada(),nota("07",new BigDecimal("2"),new BigDecimal("190.00")));
        assertEquals("322.03",nota.get("op_gravada"));
        assertEquals("57.97",nota.get("igv"));
        assertEquals("380.00",nota.get("total"));
    }

    /// El `09` lleva la REBAJA, no el importe nuevo: de 155.00 a 140.00 sobre 4 ítems son
    /// 4 x 15.00 = 60.00. Confundirlos devuelve casi diez veces de más (ver el contrato).
    @Test void disminucionEnElValorAcreditaLaRebajaYNoElImporteNuevo(){
        var nota=service.crearNotaCredito(facturaAceptada(),nota("09",new BigDecimal("4"),new BigDecimal("15.00")));
        assertEquals("50.85",nota.get("op_gravada"));
        assertEquals("9.15",nota.get("igv"));
        assertEquals("60.00",nota.get("total"));
    }

    /// EL CASO VECINO. En la ola 3 un agente dejo un `if` que comparaba el total contra
    /// `1760.00` y devolvia los numeros del contrato, con 18 tests en verde y el analizador
    /// limpio. Esto es lo unico que distingue CALCULAR de RECONOCER EL ENUNCIADO: el mismo
    /// total de la tabla del contrato, repartido en otra cantidad de items.
    ///
    /// Y no da lo mismo: por el redondeo POR LINEA, 4x155+6x190 da 1491.52/268.48 mientras
    /// que 10x176 da 1491.53/268.47. Un centavo, y del lado correcto.
    @Test void elMismoTotalRepartidoDistintoDaOtroDesglose(){
        var comoElContrato=service.crearNotaCredito(facturaAceptada(),new NotaCreditoNueva(
                UUID.randomUUID(),"01","Anulacion",
                List.of(item("Vidrio 155",new BigDecimal("4"),new BigDecimal("155.00")),
                        item("Vidrio 190",new BigDecimal("6"),new BigDecimal("190.00"))),null));
        assertEquals("1760.00",comoElContrato.get("total"));
        assertEquals("1491.52",comoElContrato.get("op_gravada"));
        assertEquals("268.48",comoElContrato.get("igv"));

        var repartidoDistinto=service.crearNotaCredito(facturaAceptada(),new NotaCreditoNueva(
                UUID.randomUUID(),"01","Anulacion",
                List.of(item("Vidrio 176",new BigDecimal("10"),new BigDecimal("176.00"))),null));
        assertEquals("1760.00",repartidoDistinto.get("total"),"El total es el mismo");
        assertEquals("1491.53",repartidoDistinto.get("op_gravada"),
                "Si esto da 1491.52 el codigo esta reconociendo el total, no calculando");
        assertEquals("268.47",repartidoDistinto.get("igv"));
    }

    // ---------- el tope ----------

    @Test void unaNotaQueSuperaElTotalNoSeNumera(){
        UUID factura=facturaAceptada();
        var excede=new NotaCreditoNueva(UUID.randomUUID(),"01","De más",
                List.of(item("De más",new BigDecimal("1"),new BigDecimal("1760.01"))),null);
        assertThrows(ReglaNegocioException.class,()->service.crearNotaCredito(factura,excede));
        assertEquals(0,(int)jdbc.queryForObject("select ultimo_correlativo from serie where serie='FN01'",Integer.class),
                "El correlativo de FN01 no se tiene que consumir si la nota se rechaza");
        assertEquals(0,(int)jdbc.queryForObject("select count(*) from venta where tipo='NOTA_CREDITO_FACTURA'",Integer.class));
    }

    @Test void dosNotasQueJuntasSuperanElTotalRechazanLaSegunda(){
        UUID factura=facturaAceptada();
        service.crearNotaCredito(factura,nota("07",new BigDecimal("1"),new BigDecimal("1000.00")));
        var segunda=nota("07",new BigDecimal("1"),new BigDecimal("1000.00"));
        var falla=assertThrows(ReglaNegocioException.class,()->service.crearNotaCredito(factura,segunda));
        assertTrue(falla.getMessage().contains("1000.00"),falla.getMessage());
        assertEquals(1,(int)jdbc.queryForObject("select ultimo_correlativo from serie where serie='FN01'",Integer.class));
    }

    @Test void dosNotasQueJuntasNoSuperanElTotalPasanLasDos(){
        UUID factura=facturaAceptada();
        var primera=service.crearNotaCredito(factura,nota("07",new BigDecimal("1"),new BigDecimal("1000.00")));
        var segunda=service.crearNotaCredito(factura,nota("07",new BigDecimal("1"),new BigDecimal("760.00")));
        assertEquals(1,primera.get("correlativo"));
        assertEquals(2,segunda.get("correlativo"));
    }

    /// El tope acumulado tiene que aguantar notas SIMULTÁNEAS sobre la misma factura.
    /// Sin un cerrojo sobre el documento modificado, cada hilo toma el suyo (el del id de
    /// su propia nota), los dos leen lo acreditado antes de que el otro inserte, los dos
    /// pasan la validación y entre los dos se pasan del total de la factura.
    @Test void notasSimultaneasSobreLaMismaFacturaNoSePasanDelTope() throws Exception {
        UUID factura=facturaAceptada();   // total 1760.00
        int hilos=6;                      // 6 x 400.00 = 2400.00 > 1760.00
        var pool=java.util.concurrent.Executors.newFixedThreadPool(hilos);
        var arranquen=new java.util.concurrent.CountDownLatch(1);
        var futuros=new java.util.ArrayList<java.util.concurrent.Future<Boolean>>();
        for(int i=0;i<hilos;i++){
            var cuerpo=nota("07",new BigDecimal("1"),new BigDecimal("400.00"));
            futuros.add(pool.submit(()->{
                arranquen.await();
                try { service.crearNotaCredito(factura,cuerpo); return true; }
                catch(ReglaNegocioException rechazada){ return false; }
            }));
        }
        arranquen.countDown();
        int aceptadas=0;
        for(var f:futuros) if(f.get(60,java.util.concurrent.TimeUnit.SECONDS)) aceptadas++;
        pool.shutdown();

        var acreditado=jdbc.queryForObject(
                "select coalesce(sum(total),0) from venta where documento_modificado_id=?",BigDecimal.class,factura);
        assertTrue(acreditado.compareTo(new BigDecimal("1760.00"))<=0,
                "Se acreditaron "+acreditado.toPlainString()+" sobre una factura de 1760.00");
        assertEquals(4,aceptadas,"Entran exactamente cuatro notas de 400.00 en 1760.00");
        assertEquals(aceptadas,(int)jdbc.queryForObject("select ultimo_correlativo from serie where serie='FN01'",Integer.class),
                "Las rechazadas no tienen que consumir correlativo");
    }

    // ---------- sobre qué se puede emitir ----------

    @Test void noSePuedeSobreUnaFacturaQueNoEstaAceptada(){
        UUID id=UUID.randomUUID();
        service.crear(new VentaNueva(id,"FACTURA",conRuc,"CONTADO",
                List.of(item("Vidrio",new BigDecimal("1"),new BigDecimal("118.00"))),null,"CLIENTE",null));
        var n=nota("01",new BigDecimal("1"),new BigDecimal("118.00"));
        var falla=assertThrows(ReglaNegocioException.class,()->service.crearNotaCredito(id,n));
        assertTrue(falla.getMessage().contains("ACEPTADA"),falla.getMessage());
    }

    @Test void noSePuedeSobreUnaVentaRechazada(){
        UUID id=boletaNumerada();
        jdbc.update("update venta set estado='RECHAZADA' where id=?",id);
        var n=nota("01",new BigDecimal("1"),new BigDecimal("123.00"));
        assertThrows(ReglaNegocioException.class,()->service.crearNotaCredito(id,n));
    }

    @Test void noSePuedeSobreUnaCotizacion(){
        UUID id=UUID.randomUUID();
        service.crear(new VentaNueva(id,"COTIZACION",conDni,"CONTADO",
                List.of(item("Vidrio",new BigDecimal("1"),new BigDecimal("50.00"))),null,"CLIENTE",null));
        var n=nota("01",new BigDecimal("1"),new BigDecimal("50.00"));
        var falla=assertThrows(ReglaNegocioException.class,()->service.crearNotaCredito(id,n));
        assertTrue(falla.getMessage().contains("COTIZACION"),falla.getMessage());
    }

    @Test void noSePuedeSobreOtraNotaDeCredito(){
        UUID factura=facturaAceptada();
        var primera=service.crearNotaCredito(factura,nota("07",new BigDecimal("1"),new BigDecimal("380.00")));
        UUID idPrimera=(UUID)primera.get("id");
        var n=nota("07",new BigDecimal("1"),new BigDecimal("100.00"));
        assertThrows(ReglaNegocioException.class,()->service.crearNotaCredito(idPrimera,n));
    }

    @Test void sobreUnComprobanteQueNoExisteEsNoEncontrado(){
        var n=nota("01",new BigDecimal("1"),new BigDecimal("10.00"));
        assertThrows(NoSuchElementException.class,()->service.crearNotaCredito(UUID.randomUUID(),n));
    }

    // ---------- serie, tipo, cliente, idempotencia ----------

    @Test void laSerieSaleDeLoQueModificaYNoDeLoQueLaNotaEs(){
        var deFactura=service.crearNotaCredito(facturaAceptada(),nota("07",new BigDecimal("1"),new BigDecimal("380.00")));
        assertEquals("FN01",deFactura.get("serie"));
        assertEquals("NOTA_CREDITO_FACTURA",deFactura.get("tipo"));
        var deBoleta=service.crearNotaCredito(boletaNumerada(),nota("06",new BigDecimal("1"),new BigDecimal("123.00")));
        assertEquals("BN01",deBoleta.get("serie"));
        assertEquals("NOTA_CREDITO_BOLETA",deBoleta.get("tipo"));
    }

    @Test void laNotaHeredaElClienteDelDocumentoModificado(){
        UUID factura=facturaAceptada();
        var nota=service.crearNotaCredito(factura,nota("07",new BigDecimal("1"),new BigDecimal("380.00")));
        @SuppressWarnings("unchecked") var cliente=(java.util.Map<String,Object>)nota.get("cliente");
        assertEquals("20557912879",cliente.get("numero_documento"));
        assertEquals("RUC",cliente.get("tipo_documento"));
    }

    @Test void laNotaQuedaNumeradaYListaParaLaColaDeEnvio(){
        var nota=service.crearNotaCredito(facturaAceptada(),nota("07",new BigDecimal("1"),new BigDecimal("380.00")));
        assertEquals("NUMERADA",nota.get("estado"));
        assertNotNull(nota.get("correlativo"));
        assertNotNull(nota.get("fecha_emision"));
        assertEquals("07",nota.get("motivo_codigo"));
    }

    @Test void reintentoConElMismoIdNoConsumeOtroCorrelativo(){
        UUID factura=facturaAceptada();
        var cuerpo=nota("07",new BigDecimal("1"),new BigDecimal("380.00"));
        var primera=service.crearNotaCredito(factura,cuerpo);
        var segunda=service.crearNotaCredito(factura,cuerpo);
        assertEquals(primera.get("correlativo"),segunda.get("correlativo"));
        assertEquals(1,(int)jdbc.queryForObject("select ultimo_correlativo from serie where serie='FN01'",Integer.class));
    }

    @Test void mismoIdConOtroContenidoProduceConflicto(){
        UUID factura=facturaAceptada();
        var cuerpo=nota("07",new BigDecimal("1"),new BigDecimal("380.00"));
        service.crearNotaCredito(factura,cuerpo);
        var distinta=new NotaCreditoNueva(cuerpo.id(),"07","Otro motivo",
                List.of(item("Otra cosa",new BigDecimal("1"),new BigDecimal("100.00"))),null);
        assertThrows(ConflictoException.class,()->service.crearNotaCredito(factura,distinta));
    }

    // ---------- el cuerpo ----------

    @Test void unMotivoFueraDelCatalogoImplementadoSeRechaza(){
        UUID factura=facturaAceptada();
        for(String fuera:List.of("04","05","08","10","13","99")){
            var n=new NotaCreditoNueva(UUID.randomUUID(),fuera,"Motivo",
                    List.of(item("x",new BigDecimal("1"),new BigDecimal("10.00"))),null);
            assertThrows(IllegalArgumentException.class,()->service.crearNotaCredito(factura,n),
                    "El motivo "+fuera+" no está implementado y no debería pasar");
        }
    }

    @Test void elMotivoEnBlancoSeRechaza(){
        UUID factura=facturaAceptada();
        var n=new NotaCreditoNueva(UUID.randomUUID(),"07","   ",
                List.of(item("x",new BigDecimal("1"),new BigDecimal("10.00"))),null);
        assertThrows(IllegalArgumentException.class,()->service.crearNotaCredito(factura,n));
    }

    /// `]]>` en el motivo cierra el CDATA del XML y lo deja malformado. Eso NO falla en el
    /// request: falla en el worker, que loguea y sigue, así que la nota queda numerada y se
    /// reintenta para siempre sin llegar a SUNAT. Es el modo de falla de E20. Se rechaza en
    /// el borde de la API para que el usuario se entere en el momento.
    @Test void unMotivoQueCierraElCdataSeRechazaEnElBorde(){
        UUID factura=facturaAceptada();
        var n=new NotaCreditoNueva(UUID.randomUUID(),"07","Cierra el CDATA]]> y sigue",
                List.of(item("x",new BigDecimal("1"),new BigDecimal("10.00"))),null);
        var falla=assertThrows(IllegalArgumentException.class,()->service.crearNotaCredito(factura,n));
        assertTrue(falla.getMessage().contains("]]>"),falla.getMessage());
        assertEquals(0,(int)jdbc.queryForObject("select ultimo_correlativo from serie where serie='FN01'",Integer.class));
    }

    /// Mas de 250 caracteres pegaba contra el VARCHAR(250) y salia como 409 "El dato ya esta
    /// registrado", que para un campo largo es mentira. Ahora es un 400 que dice que pasa.
    @Test void unMotivoDemasiadoLargoSeRechazaConUnMensajeQueSeEntiende(){
        UUID factura=facturaAceptada();
        var n=new NotaCreditoNueva(UUID.randomUUID(),"07","x".repeat(251),
                List.of(item("x",new BigDecimal("1"),new BigDecimal("10.00"))),null);
        var falla=assertThrows(IllegalArgumentException.class,()->service.crearNotaCredito(factura,n));
        assertTrue(falla.getMessage().contains("250"),falla.getMessage());
    }

    /// Y lo que SI tiene que pasar: acentos, comillas, `&` y texto que parece XML viajan
    /// bien dentro del CDATA. No hay que bloquear de más.
    @Test void unMotivoConAcentosComillasYTextoQuePareceXmlSiPasa(){
        var nota=service.crearNotaCredito(facturaAceptada(),new NotaCreditoNueva(UUID.randomUUID(),"07",
                "Devolución de 2 planchas & \"rotas\" <cbc:ResponseCode>99</cbc:ResponseCode> ñ",
                List.of(item("Vidrio",new BigDecimal("1"),new BigDecimal("380.00"))),null));
        assertEquals("NUMERADA",nota.get("estado"));
        assertTrue(((String)nota.get("motivo_descripcion")).contains("ñ"));
    }

    @Test void unaNotaSinItemsSeRechaza(){
        UUID factura=facturaAceptada();
        var n=new NotaCreditoNueva(UUID.randomUUID(),"07","Motivo",List.of(),null);
        assertThrows(IllegalArgumentException.class,()->service.crearNotaCredito(factura,n));
    }

    /// En E23 este test afirmaba lo CONTRARIO: que el endpoint devolvía 422, porque el PDF
    /// habría salido rotulado "BOLETA DE VENTA ELECTRÓNICA" y con tipo 03 en el QR. E24
    /// implementó la impresa según el Anexo N.º 3, así que ahora el papel sí se entrega.
    /// Se deja dado vuelta, y no borrado, para que quede el rastro de por qué estuvo
    /// bloqueado. El detalle de los campos del Anexo está en `NotaCreditoPdfTest`.
    @Test void elPdfDeUnaNotaYaSeEntrega(){
        var nota=service.crearNotaCredito(facturaAceptada(),nota("07",new BigDecimal("1"),new BigDecimal("380.00")));
        UUID idNota=(UUID)nota.get("id");
        var pdf=contexto.getBean(VentaPdfService.class);
        byte[] papel=assertDoesNotThrow(()->pdf.generar(idNota,"A4"));
        assertTrue(papel.length>1000,"un PDF de verdad pesa más que esto: "+papel.length);
        assertEquals("%PDF",new String(papel,0,4,java.nio.charset.StandardCharsets.US_ASCII));
    }

    /// La base tiene que rechazar una nota mal formada aunque Java la deje pasar: un
    /// script, una restauración o una migración futura no tienen que poder escribirla.
    @Test void laBaseRechazaUnaNotaSinDocumentoModificado(){
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->
            jdbc.update("insert into venta(id,tipo,estado,serie,correlativo,cliente_id,fecha_emision,forma_pago," +
                    "op_gravada,igv,total,contenido_hash,creado_en,actualizado_en) " +
                    "values(?,'NOTA_CREDITO_FACTURA','NUMERADA','FN01',99,?,current_date,'CONTADO',1,0,1,'x',now(),now())",
                    UUID.randomUUID(),conRuc));
    }

    @Test void laBaseRechazaUnMotivoFueraDelCatalogo09(){
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->
            jdbc.update("insert into venta(id,tipo,estado,serie,correlativo,cliente_id,fecha_emision,forma_pago," +
                    "op_gravada,igv,total,documento_modificado_id,motivo_codigo,motivo_descripcion,contenido_hash,creado_en,actualizado_en) " +
                    "values(?,'NOTA_CREDITO_FACTURA','NUMERADA','FN01',98,?,current_date,'CONTADO',1,0,1,?,'04','Descuento global','x',now(),now())",
                    UUID.randomUUID(),conRuc,facturaAceptada()));
    }
}
