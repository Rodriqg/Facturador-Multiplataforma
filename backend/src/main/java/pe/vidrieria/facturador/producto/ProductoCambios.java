package pe.vidrieria.facturador.producto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductoCambios(
    @Size(max = 30) String codigo,
    @Size(max = 150) String nombre,
    TipoPrecio tipoPrecio,
    @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precioConIgv,
    UnidadSunat unidadSunat,
    Boolean activo
) {
    public boolean vacio() {
        return codigo == null && nombre == null && tipoPrecio == null
            && precioConIgv == null && unidadSunat == null && activo == null;
    }
}
