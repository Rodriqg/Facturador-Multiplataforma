package pe.vidrieria.facturador.emision;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Adaptador intercambiable para el servicio de emisión electrónica. */
public interface EmisionPort {
    Respuesta enviarFactura(Documento documento);
    Respuesta enviarResumen(Resumen resumen);
    Respuesta consultarResumen(String ticket);
    /** Consulta CDR por identidad de comprobante luego de un timeout de envío. Null indica que SUNAT no lo registra aún. */
    default Respuesta consultarCdrDocumento(Documento documento) { return null; }

    record Documento(UUID ventaId, String nombreArchivo, byte[] xmlFirmado) { }
    record Resumen(UUID id, LocalDate fecha, int correlativo, String nombreArchivo,
                   byte[] xmlFirmado, List<UUID> ventas) { }
    record Respuesta(String codigo, String mensaje, String ticket, byte[] cdr, boolean aceptado) { }
}
