package pe.vidrieria.facturador.emision;

import org.springframework.stereotype.Service;

/** Hace recuperación idempotente: un timeout nunca dispara un reenvío sin consultar SUNAT. */
@Service
public class EmisionDocumentoService {
    private final EmisionPort emision;
    public EmisionDocumentoService(EmisionPort emision) { this.emision = emision; }

    public EmisionPort.Respuesta enviar(EmisionPort.Documento documento) {
        try {
            return emision.enviarFactura(documento);
        } catch (EmisionTimeoutException timeout) {
            EmisionPort.Respuesta estado = consultarSinTumbarElReintento(documento);
            if (estado != null) return estado;
            // Se reintenta exactamente el mismo archivo y nombre después de consultar getStatusCdr.
            return emision.enviarFactura(documento);
        }
    }

    /// Una consulta que falla significa "no sé si SUNAT lo tiene", no "no sigas
    /// intentando". Antes la excepción de `consultarCdrDocumento` subía desde
    /// acá y el reenvío de la línea siguiente nunca corría: el comprobante
    /// quedaba sin informar con el plazo legal corriendo. El archivo que se
    /// reenvía es byte por byte el mismo, así que no puede nacer un comprobante
    /// duplicado: SUNAT devuelve el CDR que ya tenga, o el código de rechazo.
    private EmisionPort.Respuesta consultarSinTumbarElReintento(EmisionPort.Documento documento) {
        try {
            return emision.consultarCdrDocumento(documento);
        } catch (RuntimeException noSePudoConsultar) {
            return null;
        }
    }
}
