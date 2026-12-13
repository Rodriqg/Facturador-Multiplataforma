package pe.vidrieria.facturador.producto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductoNuevo(
    @NotNull UUID id,
    @Size(max = 30) String codigo,
    @NotBlank @Size(max = 150) String nombre,
    @NotNull TipoPrecio tipoPrecio,
    @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precioConIgv,
    UnidadSunat unidadSunat
) { }
