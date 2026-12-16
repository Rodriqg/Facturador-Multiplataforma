package pe.vidrieria.facturador.venta;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties={"facturador.jwt-secret=pdf-tests-secret-that-is-longer-than-32-bytes",
        "facturador.admin-password=temporal-test-password", "facturador.sunat-ruc=20000000001",
        "facturador.sunat-razon-social=Comercio de Prueba"})
@AutoConfigureMockMvc(addFilters=false)
@Testcontainers(disabledWithoutDocker=true)
class VentaPdfIntegracionTest {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:17")
            .withDatabaseName("facturador").withUsername("facturador").withPassword("facturador");
    @DynamicPropertySource static void base(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url",POSTGRES::getJdbcUrl);p.add("spring.datasource.username",POSTGRES::getUsername);
        p.add("spring.datasource.password",POSTGRES::getPassword);
    }
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    UUID numerada,pendiente;

    @BeforeEach void preparar() {
        jdbc.execute("TRUNCATE emision_documento,resumen_diario_venta,resumen_diario,venta_item,cuota,venta,cliente CASCADE");
        var ahora=java.time.OffsetDateTime.now(); UUID cliente=UUID.randomUUID();numerada=UUID.randomUUID();pendiente=UUID.randomUUID();
        jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,direccion,frecuente,activo,creado_en,actualizado_en) values(?,?,?,?,?,false,true,?,?)",
                cliente,"SIN_DOCUMENTO",null,"Cliente PDF","Lima",ahora,ahora);
        insertarVenta(numerada,cliente,"NUMERADA","B001",42);
        insertarVenta(pendiente,cliente,"PENDIENTE",null,null);
        // 3 x 41.00 = 123.00, que es el total de la venta: el precio unitario
        // y el importe son distintos a propósito, para que una sola cifra no
        // pueda hacer pasar las dos columnas.
        jdbc.update("insert into venta_item(venta_id,descripcion,unidad_sunat,ancho_cm,alto_cm,cantidad,modo_precio,precio_unitario_con_igv,valor_unitario,importe_con_igv,valor_venta,igv) values(?,?,?,?,?,?,?,?,?,?,?,?)",
                numerada,"Espejo","METRO",new java.math.BigDecimal("13.00"),new java.math.BigDecimal("50.00"),3,"UNITARIO",
                new java.math.BigDecimal("41.000000"),
                new java.math.BigDecimal("34.7457627119"),new java.math.BigDecimal("123.00"),new java.math.BigDecimal("104.24"),new java.math.BigDecimal("18.76"));
    }

    @Test void generaPdfConLeyendaYQrEnLosTresFormatos() throws Exception {
        for(String formato:new String[]{"A4","TICKET_80","TICKET_58"}) {
            byte[] pdf=mvc.perform(get("/api/v1/ventas/{id}/pdf",numerada).param("formato",formato))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
            try(var document=Loader.loadPDF(pdf)) {
                String texto=new PDFTextStripper().getText(document).replaceAll("\\s+"," ");
                assertTrue(texto.contains("Representación impresa de la boleta de venta electrónica"),formato);
                assertTrue(texto.contains("20000000001"),formato);
                assertTrue(texto.contains("IGV: S/ 18.76"),formato);
                // La medida es lo que identifica la pieza: sin ella, tres cortes
                // distintos del mismo vidrio salen con el mismo texto.
                assertTrue(texto.contains("Espejo (13 x 50 cm)"),formato);
                // El precio unitario salía como "S/ 41", a medio escribir.
                assertTrue(texto.contains("41.00"),formato);
                if(formato.equals("A4")) {
                    assertTrue(texto.contains("CANT."),formato);
                    assertTrue(texto.contains("P. UNIT."),formato);
                    // Los datos del documento van en su propio recuadro.
                    assertTrue(texto.contains("B001-00000042"),formato);
                }
                // Bloque del emisor y bloque del adquirente, separados.
                assertTrue(texto.contains("Comercio de Prueba"),formato);
                assertTrue(texto.contains("Apellidos y nombres: Cliente PDF"),formato);
                long imagenes=0;
                for(var nombre:document.getPage(0).getResources().getXObjectNames())
                    if(document.getPage(0).getResources().getXObject(nombre) instanceof PDImageXObject) imagenes++;
                assertEquals(1,imagenes,"QR embebido en "+formato);
            }
        }
    }

    /// El anexo II de la RS 318-2017 pide "apellidos y nombres" para una
    /// persona y "denominación o razón social" para una empresa. Antes la
    /// etiqueta era siempre "Cliente", que no es ninguna de las dos.
    @Test void elNombreDelAdquirenteSeEtiquetaSegunSuDocumento() throws Exception {
        jdbc.update("update cliente set tipo_documento='RUC', numero_documento='20111111111', nombre='Comercial Los Andes S.A.C.'");
        byte[] pdf=mvc.perform(get("/api/v1/ventas/{id}/pdf",numerada).param("formato","A4").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try(var document=Loader.loadPDF(pdf)) {
            String texto=new PDFTextStripper().getText(document).replaceAll("\\s+"," ");
            assertTrue(texto.contains("Denominación o razón social: Comercial Los Andes S.A.C."),texto);
            assertTrue(texto.contains("RUC: 20111111111"),texto);
        }
    }

    @Test void ventaSinNumeroDevuelve409() throws Exception {
        mvc.perform(get("/api/v1/ventas/{id}/pdf",pendiente).accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isConflict());
    }

    @Test void estadoTerminalDelResumenSeConsultaEnElDetalleDeVenta() throws Exception {
        UUID resumen=UUID.randomUUID();
        jdbc.update("insert into resumen_diario(id,fecha_emision,correlativo,estado,nombre_archivo,xml_firmado,intentos) " +
                "values (?,current_date,1,'REQUIERE_ATENCION','rc.xml',?,8)",resumen,new byte[]{1});
        jdbc.update("insert into resumen_diario_venta(resumen_id,venta_id) values(?,?)",resumen,numerada);

        mvc.perform(get("/api/v1/ventas/{id}",numerada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sunat.estado").value("REQUIERE_ATENCION"));
    }

    private void insertarVenta(UUID id,UUID cliente,String estado,String serie,Integer correlativo) {
        jdbc.update("insert into venta(id,tipo,estado,serie,correlativo,cliente_id,fecha_emision,forma_pago,usar_direccion,op_gravada,igv,total,contenido_hash,creado_en,actualizado_en) values(?,?,?,?,?,?,current_date,'CONTADO','CLIENTE',?,?,?,'test-hash',now(),now())",
                id,"BOLETA",estado,serie,correlativo,cliente,new java.math.BigDecimal("104.24"),new java.math.BigDecimal("18.76"),new java.math.BigDecimal("123.00"));
    }
}
