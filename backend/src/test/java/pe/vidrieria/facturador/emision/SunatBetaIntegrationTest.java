package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba optativa: nunca se conecta a beta durante el verify normal. */
class SunatBetaIntegrationTest {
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
                    "RUC",cliente,"Cliente de prueba",List.of(new GeneradorXmlSunat.Item("Prueba de integración beta","NIU",
                    BigDecimal.ONE,new BigDecimal("10.000000"),new BigDecimal("8.47"),new BigDecimal("1.53"),new BigDecimal("10.00")))));
            byte[] signed=new FirmadorXmlSunat(p12.toString(),"fixture-pass").firmar(unsigned);
            var adapter=new SunatDirectoAdapter("https://e-beta.sunat.gob.pe/ol-ti-itcpfegem-beta/billService",ruc,"MODDATOS","MODDATOS");
            var response=adapter.enviarFactura(new EmisionPort.Documento(java.util.UUID.randomUUID(),
                    ruc+"-01-F001-"+numero+".xml",signed));
            assertNotNull(response);
            assertNotNull(response.cdr(),"El beta no devolvió CDR: "+response.codigo()+" "+response.mensaje());
            System.out.println("SUNAT BETA respuesta="+response.codigo()+" mensaje="+response.mensaje()+" cdr_bytes="+response.cdr().length);
        } finally { java.nio.file.Files.deleteIfExists(p12); }
    }
    private String env(String name) {
        String value=System.getenv(name);
        assertNotNull(value,"Defina "+name+" en el entorno de la prueba beta");
        assertFalse(value.isBlank(),"Defina "+name+" en el entorno de la prueba beta");
        return value;
    }
}
