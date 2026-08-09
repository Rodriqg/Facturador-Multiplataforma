package com.vidrieria.sistemavidrieria.facturacion.dto.request;

import com.vidrieria.sistemavidrieria.facturacion.model.enums.ModoPrecio;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DetalleComprobanteItemRequest {
    @NotNull(message = "El id de producto es obligatorio")
    private Long productoId;

    @NotNull(message = "La cantidad es obligatorio")
    @Min(value = 1, message = "La cantidad debe ser al menos 1")
    private Integer cantidad;

    @NotNull(message = "El tipo de precio es obligatorio")
    private ModoPrecio modoPrecio;

    @NotNull(message = "El precio con IGV es obligatorio")
    private BigDecimal precioConIgv;

    private BigDecimal cantidadMedida;
    private BigDecimal anchoCm;
    private BigDecimal altoCm;
    private String infoExtra;
}
