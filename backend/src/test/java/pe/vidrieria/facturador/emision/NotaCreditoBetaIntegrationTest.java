package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/// Prueba optativa contra el beta de SUNAT: nunca corre en el `verify` normal.
/// Se enciende con `-Dsunat.beta=true` y necesita `SUNAT_BETA_RUC` y
/// `SUNAT_BETA_RAZON_SOCIAL`. Credenciales `MODDATOS/MODDATOS` — el beta **no valida
/// credenciales reales**, así que las de producción no sirven acá y tampoco hacen falta.
///
/// El segundo test es el que **decide la arquitectura** (brief de E23): si el beta acepta
/// una nota sobre BOLETA enviada individualmente, hay un solo circuito para las dos. Si la
/// rechaza, hay que meterla en el resumen diario.
class NotaCreditoBetaIntegrationTest {
    private static final String BETA = "https://e-beta.sunat.gob.pe/ol-ti-itcpfegem-beta/billService";

    @Test @EnabledIfSystemProperty(named="sunat.beta",matches="true")
    void notaSobreFacturaIndividualDevuelveCdrAceptado() throws Exception {
        emitirYAfirmar("FN01", envOpcional("SUNAT_BETA_NOTA_FACTURA_CORRELATIVO","1"),
                envOpcional("SUNAT_BETA_FACTURA_AFECTADA","F001-6"), "01", "07",
                "Devolucion de una plancha");
    }

    @Test @EnabledIfSystemProperty(named="sunat.beta",matches="true")
    void notaSobreBoletaIndividualDevuelveCdrAceptado() throws Exception {
        emitirYAfirmar("BN01", envOpcional("SUNAT_BETA_NOTA_BOLETA_CORRELATIVO","1"),
                envOpcional("SUNAT_BETA_BOLETA_AFECTADA","B001-1"), "03", "07",
                "Devolucion de una plancha");
    }

    private void emitirYAfirmar(String serie, String correlativoTexto, String afectado,
                                String tipoAfectado, String motivo, String sustento) throws Exception {
        String ruc = env("SUNAT_BETA_RUC"), razon = env("SUNAT_BETA_RAZON_SOCIAL");
        int correlativo = Integer.parseInt(correlativoTexto);
        LocalDate fecha = LocalDate.now();

        var items = List.of(new GeneradorXmlSunat.Item("Vidrio templado 6mm", "UNIDAD", new BigDecimal("1"),
                new BigDecimal("84.745763"), new BigDecimal("84.75"), new BigDecimal("15.25"), new BigDecimal("100.00")));
        byte[] sinFirmar = new GeneradorXmlSunat().notaCredito(new GeneradorXmlSunat.NotaCredito(ruc, razon, serie,
                correlativo, fecha, "DNI", "12345678", "CLIENTE DE PRUEBA",
                afectado, tipoAfectado, motivo, sustento, items));

        var p12 = certificadoDescartable();
        byte[] firmado = new FirmadorXmlSunat(p12, "fixture-pass").firmar(sinFirmar);

        // SUNAT valida el nombre: las notas son tipo 07 del catálogo 01, no 01 ni 03.
        String archivo = ruc + "-07-" + serie + "-" + correlativo + ".xml";
        var adapter = new SunatDirectoAdapter(BETA, ruc, "MODDATOS", "MODDATOS", "");
        var respuesta = adapter.enviarFactura(new EmisionPort.Documento(UUID.randomUUID(), archivo, firmado));

        System.out.println("### nota " + serie + "-" + correlativo + " sobre " + afectado
                + " (motivo " + motivo + ") -> codigo=" + respuesta.codigo() + " mensaje=" + respuesta.mensaje()
                + " aceptado=" + respuesta.aceptado() + " cdr=" + (respuesta.cdr() == null ? "NO" : respuesta.cdr().length + " bytes"));

        assertNotNull(respuesta, "SUNAT no devolvió respuesta");
        assertNotNull(respuesta.cdr(), "SUNAT no entregó CDR: " + respuesta.codigo() + " " + respuesta.mensaje());
        assertEquals("0", respuesta.codigo(), "SUNAT no aceptó la nota: " + respuesta.codigo() + " " + respuesta.mensaje());
        assertTrue(respuesta.aceptado(), "SUNAT devolvió CDR pero no aceptada");
    }

    private static String certificadoDescartable() throws Exception {
        var p12 = java.nio.file.Files.createTempFile("e23-beta-fixture-", ".p12");
        java.nio.file.Files.deleteIfExists(p12);
        String keytool = java.nio.file.Path.of(System.getProperty("java.home"), "bin", "keytool").toString();
        var proceso = new ProcessBuilder(keytool, "-genkeypair", "-alias", "fixture", "-keyalg", "RSA", "-keysize", "2048",
                "-validity", "2", "-storetype", "PKCS12", "-keystore", p12.toString(), "-storepass", "fixture-pass",
                "-keypass", "fixture-pass", "-dname", "CN=E23 Beta Fixture", "-noprompt").redirectErrorStream(true).start();
        assertEquals(0, proceso.waitFor(), new String(proceso.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        return p12.toString();
    }

    private static String env(String nombre) {
        String valor = System.getenv(nombre);
        assertNotNull(valor, "Falta la variable de entorno " + nombre);
        assertFalse(valor.isBlank(), "La variable " + nombre + " está vacía");
        return valor;
    }

    private static String envOpcional(String nombre, String porDefecto) {
        String valor = System.getenv(nombre);
        return valor == null || valor.isBlank() ? porDefecto : valor;
    }
}
