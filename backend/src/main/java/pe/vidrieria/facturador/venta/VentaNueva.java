package pe.vidrieria.facturador.venta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record VentaNueva(UUID id, String tipo, UUID clienteId, String formaPago, List<ItemNuevo> items,
                         List<CuotaNueva> cuotas, String usarDireccion, String observacion) {
    public record ItemNuevo(UUID productoId, String descripcion, String unidadSunat,
            BigDecimal anchoCm, BigDecimal altoCm, BigDecimal cantidad, String modoPrecio,
            BigDecimal precioUnitarioConIgv, BigDecimal importeConIgv) { }
    public record CuotaNueva(Integer numero, BigDecimal monto, LocalDate fechaVencimiento) { }
}
