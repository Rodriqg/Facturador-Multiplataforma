package pe.vidrieria.facturador.venta;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/// La representación impresa de la nota de crédito, contra el **Anexo N.º 3 de la
/// R.S. 318-2017**, que es lo que la vuelve una nota válida y no una boleta con otro título.
///
/// Hasta E23 este endpoint devolvía 422 a propósito, porque el PDF habría salido rotulado
/// "BOLETA DE VENTA ELECTRÓNICA" y con `03` en el QR.
@SpringBootTest(properties={"facturador.jwt-secret=tests-secret-that-is-longer-than-32-bytes","facturador.admin-password=temporal-test-password",
        "facturador.sunat-ruc=20000000001","facturador.sunat-razon-social=Vidrieria Demo SAC"})
@AutoConfigureMockMvc(addFilters=false)
@Testcontainers(disabledWithoutDocker=true)
class NotaCreditoPdfTest {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:17")
            .withDatabaseName("facturador").withUsername("facturador").withPassword("facturador");
    @DynamicPropertySource static void db(DynamicPropertyRegistry r){
        r.add("spring.datasource.url",POSTGRES::getJdbcUrl);r.add("spring.datasource.username",POSTGRES::getUsername);
        r.add("spring.datasource.password",POSTGRES::getPassword);}

    @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc; @Autowired VentaService service;
    private UUID factura, boleta;

    @BeforeEach void preparar(){
        jdbc.execute("TRUNCATE emision_documento,resumen_diario_venta,resumen_diario,venta_item,cuota,venta,cliente CASCADE");
        jdbc.update("update serie set ultimo_correlativo=0");
        UUID conRuc=UUID.randomUUID(), sinRuc=UUID.randomUUID();
        jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,direccion,frecuente,activo,creado_en,actualizado_en) values(?,'RUC','20557912879','Constructora Cliente SAC','Av. Siempre Viva 123',false,true,now(),now())",conRuc);
        jdbc.update("insert into cliente(id,tipo_documento,numero_documento,nombre,frecuente,activo,creado_en,actualizado_en) values(?,'DNI','12345678','Juana Perez',false,true,now(),now())",sinRuc);
        factura=crear("FACTURA",conRuc); boleta=crear("BOLETA",sinRuc);
    }

    private UUID crear(String tipo,UUID cliente){
        UUID id=UUID.randomUUID();
        service.crear(new VentaNueva(id,tipo,cliente,"CONTADO",
                List.of(new VentaNueva.ItemNuevo(null,"Vidrio templado","UNIDAD",null,null,
                        new BigDecimal("4"),"UNITARIO",new BigDecimal("155.00"),null)),null,"CLIENTE",null));
        jdbc.update("update venta set estado='ACEPTADA' where id=?",id);
        return id;
    }

    private String textoDelPdf(UUID id,String formato) throws Exception {
        byte[] pdf=mvc.perform(get("/api/v1/ventas/{id}/pdf",id).param("formato",formato))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try(var doc=Loader.loadPDF(pdf)){ return new PDFTextStripper().getText(doc).replaceAll("\\s+"," "); }
    }

    /// Los tres campos que el Anexo pide y que antes no existían, en los tres formatos.
    @Test void laImpresaTraeDenominacionDocumentoModificadoYMotivo() throws Exception {
        var nota=service.crearNotaCredito(factura,new NotaCreditoNueva(UUID.randomUUID(),"07",
                "Devolucion de una plancha rota",
                List.of(item("Vidrio templado",new BigDecimal("1"),new BigDecimal("155.00"))),null));
        UUID id=UUID.fromString(nota.get("id").toString());

        for(String formato:new String[]{"A4","TICKET_80","TICKET_58"}){
            String t=textoDelPdf(id,formato);
            // campo 8: la denominación, y el Anexo la pide ANTES de la numeración
            assertTrue(t.contains("NOTA DE CRÉDITO ELECTRÓNICA"),formato+": "+t);
            assertFalse(t.contains("BOLETA DE VENTA ELECTRÓNICA"),
                    formato+": no puede quedar el título viejo");
            // campos 31 y 32: qué modifica. El tipo va por su DENOMINACIÓN, no por el código.
            assertTrue(t.contains("Documento que modifica: FACTURA ELECTRÓNICA F001-00000001"),formato+": "+t);
            assertFalse(t.contains("modifica: 01"),formato+": el Anexo prohíbe el código crudo");
            // campo 11: motivo o sustento, "campo lleno"
            assertTrue(t.contains("Devolución por ítem (07)"),formato+": "+t);
            assertTrue(t.contains("Devolucion de una plancha rota"),formato+": "+t);
            assertTrue(t.contains("Representación impresa de la nota de crédito electrónica"),formato+": "+t);
        }
    }

    /// El QR lleva el tipo del catálogo 01 en el campo 2. Una nota es `07`. Con `01` o `03`
    /// el verificador de SUNAT busca un documento que no existe.
    @Test void elQrLlevaElTipo07YNoElDelComprobanteModificado() {
        var r=new VentaPdfService.Representacion("NOTA_CREDITO_FACTURA","FN01",1,
                java.time.LocalDate.of(2026,12,19),new BigDecimal("131.36"),new BigDecimal("23.64"),
                new BigDecimal("155.00"),null,"RUC","20557912879","Cliente","Lima",
                "F001-00000001","FACTURA","07","Devolucion");
        assertEquals("07",pe.vidrieria.facturador.comun.Catalogo01.codigo(r.tipo()));
        assertEquals("NOTA DE CRÉDITO ELECTRÓNICA",pe.vidrieria.facturador.comun.Catalogo01.denominacion(r.tipo()));
        assertEquals("FACTURA ELECTRÓNICA",pe.vidrieria.facturador.comun.Catalogo01.denominacion(r.modificadoTipo()));
        assertTrue(r.esNota());
    }

    /// La nota sobre una BOLETA dice que modifica una boleta, no una factura. Con el `switch`
    /// escrito al revés las dos dirían lo mismo y el test de arriba pasaría igual.
    @Test void laNotaSobreBoletaDiceQueModificaUnaBoleta() throws Exception {
        var nota=service.crearNotaCredito(boleta,new NotaCreditoNueva(UUID.randomUUID(),"06",
                "Devolucion total del pedido",
                List.of(item("Vidrio templado",new BigDecimal("4"),new BigDecimal("155.00"))),null));
        String t=textoDelPdf(UUID.fromString(nota.get("id").toString()),"A4");
        assertTrue(t.contains("Documento que modifica: BOLETA DE VENTA ELECTRÓNICA B001-00000001"),t);
        assertTrue(t.contains("Devolución total (06)"),t);
        assertTrue(t.contains("NOTA DE CRÉDITO ELECTRÓNICA"),t);
    }

    /// Que la boleta y la factura comunes sigan saliendo como antes: este cambio tocó el
    /// camino que comparten las tres.
    @Test void laBoletaYLaFacturaSiguenSaliendoIgual() throws Exception {
        String b=textoDelPdf(boleta,"A4");
        assertTrue(b.contains("BOLETA DE VENTA ELECTRÓNICA"),b);
        assertTrue(b.contains("Representación impresa de la boleta de venta electrónica"),b);
        assertFalse(b.contains("Documento que modifica"),"una boleta no modifica nada: "+b);
        assertFalse(b.contains("Motivo:"),"una boleta no tiene motivo: "+b);

        String f=textoDelPdf(factura,"A4");
        assertTrue(f.contains("FACTURA ELECTRÓNICA"),f);
        assertTrue(f.contains("Representación impresa de la factura electrónica"),f);
        assertFalse(f.contains("Documento que modifica"),f);
    }

    private static VentaNueva.ItemNuevo item(String d,BigDecimal c,BigDecimal p){
        return new VentaNueva.ItemNuevo(null,d,"UNIDAD",null,null,c,"UNITARIO",p,null);
    }
}
