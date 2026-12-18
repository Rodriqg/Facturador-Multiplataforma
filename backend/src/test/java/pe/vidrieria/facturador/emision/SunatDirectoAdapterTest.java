package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/// `getStatusCdr` no vive en el mismo servicio que `sendBill`. La URL se
/// derivaba con `endpoint.replace("billService","billConsultService")`, que
/// contra el beta apunta a un servicio que no existe: SUNAT contesta
/// `SoapFault: Internal Error` a cada llamada. Sin endpoint de consulta
/// configurado no hay que llamar a nadie.
class SunatDirectoAdapterTest {
    private static final String BETA = "https://e-beta.sunat.gob.pe/ol-ti-itcpfegem-beta/billService";

    @Test void sinEndpointDeConsultaNoSeConsultaElCdr() {
        var adapter = new SunatDirectoAdapter(BETA, "20000000001", "MODDATOS", "MODDATOS", "");
        var documento = new EmisionPort.Documento(UUID.randomUUID(), "20000000001-01-F001-1.xml",
                "<Invoice/>".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        assertNull(adapter.consultarCdrDocumento(documento),
                "sin SUNAT_CONSULTA_ENDPOINT la consulta del CDR no se intenta: devuelve null");
    }

    @Test void elRucEsObligatorioParaElAdaptadorDirecto() {
        assertThrows(IllegalStateException.class,
                () -> new SunatDirectoAdapter(BETA, "", "MODDATOS", "MODDATOS", ""));
    }
}
