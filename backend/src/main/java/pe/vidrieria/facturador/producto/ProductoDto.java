package pe.vidrieria.facturador.producto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ProductoDto(
    UUID id,
    String codigo,
    String nombre,
    TipoPrecio tipoPrecio,
    String precioConIgv,
    UnidadSunat unidadSunat,
    AfectacionIgv afectacionIgv,
    boolean activo,
    OffsetDateTime creadoEn,
    OffsetDateTime actualizadoEn
) {
    public static ProductoDto desde(Producto producto) {
        return new ProductoDto(producto.getId(), producto.getCodigo(), producto.getNombre(),
            producto.getTipoPrecio(), producto.getPrecioConIgv().toPlainString(), producto.getUnidadSunat(),
            producto.getAfectacionIgv(), producto.isActivo(), producto.getCreadoEn(),
            producto.getActualizadoEn());
    }
}
