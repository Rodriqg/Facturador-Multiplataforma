package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.jdbc.core.JdbcTemplate;
import pe.vidrieria.facturador.venta.VentaPdfService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba optativa: nunca se conecta a beta durante el verify normal. */
class SunatBetaIntegrationTest {
    @Test @EnabledIfSystemProperty(named="sunat.beta",matches="true")
    void envioRealDeBoletasPorResumenDiarioDevuelveCdrAceptado() throws Exception {
        String ruc=env("SUNAT_BETA_RUC"), razon=env("SUNAT_BETA_RAZON_SOCIAL");
        int numero=Integer.parseInt(env("SUNAT_BETA_CORRELATIVO"));
        var p12=java.nio.file.Files.createTempFile("e11a-beta-fixture-", ".p12");
        try {
            java.nio.file.Files.deleteIfExists(p12);
            String keytool=java.nio.file.Path.of(System.getProperty("java.home"),"bin","keytool").toString();
            var process=new ProcessBuilder(keytool,"-genkeypair","-alias","fixture","-keyalg","RSA","-keysize","2048",
                    "-validity","2","-storetype","PKCS12","-keystore",p12.toString(),"-storepass","fixture-pass",
                    "-keypass","fixture-pass","-dname","CN=E11a Beta Fixture","-noprompt").redirectErrorStream(true).start();
            assertEquals(0,process.waitFor(),new String(process.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));

            var generador=new GeneradorXmlSunat();
            LocalDate fecha=LocalDate.now();
            var boletas=List.of(
                    new GeneradorXmlSunat.Boleta(fecha,"B001",numero,"SIN_DOCUMENTO",null,"CLIENTES VARIOS",
                            new BigDecimal("10.00"),new BigDecimal("1.80"),new BigDecimal("11.80")),
                    new GeneradorXmlSunat.Boleta(fecha,"B001",numero+1,"SIN_DOCUMENTO",null,"CLIENTES VARIOS",
                            new BigDecimal("20.00"),new BigDecimal("3.60"),new BigDecimal("23.60")));
            int correlativoResumen=Integer.parseInt(envOpcional("SUNAT_BETA_RESUMEN_CORRELATIVO","1"));
            var resumen=new GeneradorXmlSunat.ResumenDiario(ruc,razon,fecha,correlativoResumen,boletas);
            byte[] xmlFirmado=new FirmadorXmlSunat(p12.toString(),"fixture-pass").firmar(generador.resumen(resumen));
            String fechaArchivo=fecha.toString().replace("-","");
            String nombreArchivo=ruc+"-RC-"+fechaArchivo+"-"+correlativoResumen+".xml";
            var adapter=new SunatDirectoAdapter("https://e-beta.sunat.gob.pe/ol-ti-itcpfegem-beta/billService",ruc,"MODDATOS","MODDATOS","");
            var envio=adapter.enviarResumen(new EmisionPort.Resumen(java.util.UUID.randomUUID(),fecha,correlativoResumen,
                    nombreArchivo,xmlFirmado,List.of()));
            assertNotNull(envio,"SUNAT no devolvió respuesta al envío del resumen");
            assertNotNull(envio.ticket(),"SUNAT no devolvió ticket: "+envio.codigo()+" "+envio.mensaje());
            assertFalse(envio.ticket().isBlank(),"SUNAT devolvió ticket vacío");

            EmisionPort.Respuesta consulta=null;
            long limite=System.nanoTime()+java.time.Duration.ofMinutes(3).toNanos();
            while(System.nanoTime()<limite) {
                consulta=adapter.consultarResumen(envio.ticket());
                if(consulta!=null && consulta.cdr()!=null) break;
                Thread.sleep(3000);
            }
            assertNotNull(consulta,"SUNAT no respondió la consulta del ticket "+envio.ticket());
            assertNotNull(consulta.cdr(),"SUNAT no entregó CDR para ticket "+envio.ticket()+": "+consulta.codigo()+" "+consulta.mensaje());

            String nombreCdr="R-"+ruc+"-RC-"+fechaArchivo+"-"+correlativoResumen+".zip";
            String codigoCdr=codigoRespuestaCdr(consulta.cdr());
            System.out.println("SUNAT BETA boletas ticket="+envio.ticket()+" CDR="+nombreCdr+" ResponseCode="+codigoCdr);
            assertEquals("0",codigoCdr,"El CDR debe ser aceptado; ticket="+envio.ticket()+", nombre="+nombreCdr);
        } finally { java.nio.file.Files.deleteIfExists(p12); }
    }

    private String codigoRespuestaCdr(byte[] zip) throws Exception {
        try(var entrada=new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(zip))) {
            java.util.zip.ZipEntry archivo;
            while((archivo=entrada.getNextEntry())!=null) {
                if(!archivo.isDirectory() && archivo.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".xml")) {
                    var factory=javax.xml.parsers.DocumentBuilderFactory.newInstance(); factory.setNamespaceAware(true);
                    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
                    var documento=factory.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(entrada.readAllBytes()));
                    var nodos=documento.getElementsByTagNameNS("*","ResponseCode");
                    assertTrue(nodos.getLength()>0,"El CDR XML no contiene ResponseCode: "+archivo.getName());
                    return nodos.item(0).getTextContent().trim();
                }
            }
        }
        fail("SUNAT devolvió un CDR que no contiene XML");
        return null;
    }

    @Test @EnabledIfSystemProperty(named="sunat.beta",matches="true")
    void envioRealAlBetaDevuelveCdr() throws Exception {
        String ruc=env("SUNAT_BETA_RUC"), razon=env("SUNAT_BETA_RAZON_SOCIAL"), cliente=env("SUNAT_BETA_CLIENTE_RUC");
        int numero=Integer.parseInt(env("SUNAT_BETA_CORRELATIVO"));
        var p12=java.nio.file.Files.createTempFile("e6-beta-fixture-", ".p12");
        try {
            java.nio.file.Files.deleteIfExists(p12);
            String keytool=java.nio.file.Path.of(System.getProperty("java.home"),"bin","keytool").toString();
            var process=new ProcessBuilder(keytool,"-genkeypair","-alias","fixture","-keyalg","RSA","-keysize","2048",
                    "-validity","2","-storetype","PKCS12","-keystore",p12.toString(),"-storepass","fixture-pass",
                    "-keypass","fixture-pass","-dname","CN=E6 Beta Fixture","-noprompt").redirectErrorStream(true).start();
            assertEquals(0,process.waitFor(),new String(process.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
            var generador=new GeneradorXmlSunat();
            byte[] unsigned=generador.factura(new GeneradorXmlSunat.Factura(ruc,razon,"F001",numero,LocalDate.now(),
                    "RUC",cliente,"Cliente de prueba",List.of(new GeneradorXmlSunat.Item("Prueba de integración beta","UNIDAD",
                    BigDecimal.ONE,new BigDecimal("8.4745762712"),new BigDecimal("8.47"),new BigDecimal("1.53"),new BigDecimal("10.00")))));
            byte[] signed=new FirmadorXmlSunat(p12.toString(),"fixture-pass").firmar(unsigned);
            var adapter=new SunatDirectoAdapter("https://e-beta.sunat.gob.pe/ol-ti-itcpfegem-beta/billService",ruc,"MODDATOS","MODDATOS","");
            var response=adapter.enviarFactura(new EmisionPort.Documento(java.util.UUID.randomUUID(),
                    ruc+"-01-F001-"+numero+".xml",signed));
            assertNotNull(response);
            assertNotNull(response.cdr(),"El beta no devolvió CDR: "+response.codigo()+" "+response.mensaje());
            String digest=VentaPdfService.valorResumen(signed);
            var pdfs=new VentaPdfService(new JdbcTemplate(),ruc,razon,"","","");
            byte[] pdf=pdfs.representar(new VentaPdfService.Representacion("FACTURA","F001",numero,LocalDate.now(),
                            new BigDecimal("8.47"),new BigDecimal("1.53"),new BigDecimal("10.00"),null,"RUC",cliente,
                            "Cliente de prueba",null),List.of(new VentaPdfService.Detalle("Prueba de integraciÃ³n beta","UNIDAD",
                            BigDecimal.ONE,new BigDecimal("10.00"),new BigDecimal("10.00"),new BigDecimal("8.47"),new BigDecimal("1.53"))),
                    "TICKET_80",digest);
            try(var pdfDoc=Loader.loadPDF(pdf)) {
                String textoPdf=new PDFTextStripper().getText(pdfDoc).replaceAll("\\s+"," ");
                assertTrue(textoPdf.contains("Representaci")&&textoPdf.contains("factura"),textoPdf);
                assertTrue(pdfDoc.getPage(0).getResources().getXObjectNames().iterator().hasNext(),"El PDF debe incluir el QR");
            }
            System.out.println("SUNAT BETA respuesta="+response.codigo()+" mensaje="+response.mensaje()+" cdr_bytes="+response.cdr().length+" pdf_bytes="+pdf.length);
            System.out.println("SUNAT BETA CDR base64="+java.util.Base64.getEncoder().encodeToString(response.cdr()));
        } finally { java.nio.file.Files.deleteIfExists(p12); }
    }
    private String env(String name) {
        String value=System.getenv(name);
        assertNotNull(value,"Defina "+name+" en el entorno de la prueba beta");
        assertFalse(value.isBlank(),"Defina "+name+" en el entorno de la prueba beta");
        return value;
    }
    private String envOpcional(String name,String predeterminado) {
        String value=System.getenv(name);
        return value==null || value.isBlank() ? predeterminado : value;
    }
}
