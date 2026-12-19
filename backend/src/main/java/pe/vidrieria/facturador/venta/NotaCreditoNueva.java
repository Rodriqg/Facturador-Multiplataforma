package pe.vidrieria.facturador.venta;

import java.util.List;
import java.util.UUID;

/// Lo que manda el cliente para emitir una nota de crédito. El `cliente` no viaja: la
/// nota hereda el del documento modificado, siempre (contrato v0.4.0). El `tipo`
/// tampoco: lo deduce el servidor de lo que se modifica.
///
/// En los motivos de alcance parcial (`07`, `09`) los `items` llevan **la diferencia**,
/// no el importe nuevo.
public record NotaCreditoNueva(UUID id, String motivoCodigo, String motivoDescripcion,
                              List<VentaNueva.ItemNuevo> items, String observacion) {
    /// Los seis del catálogo 09 que aplican a la tienda. El catálogo llega a 13.
    public static final List<String> MOTIVOS = List.of("01", "02", "03", "06", "07", "09");
    /// Alcance total: la nota lleva todos los ítems del original. Los demás son parciales.
    public static final List<String> MOTIVOS_TOTALES = List.of("01", "02", "03", "06");
}
