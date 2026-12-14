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
            EmisionPort.Respuesta estado = emision.consultarCdrDocumento(documento);
            if (estado != null) return estado;
            // Se reintenta exactamente el mismo archivo y nombre después de consultar getStatusCdr.
            return emision.enviarFactura(documento);
        }
    }
}
