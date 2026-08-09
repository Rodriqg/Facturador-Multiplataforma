package com.vidrieria.sistemavidrieria.producto.dto.request;

import com.vidrieria.sistemavidrieria.producto.model.UnidadMedida;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductoRequest {
    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotNull(message = "La unidad de medida es obligatorio")
    private UnidadMedida unidadMedida;

    @NotNull(message = "El precio es obligatorio")
    private BigDecimal precioUnidadConIgv;

    @NotBlank(message = "La descripción es obligatorio")
    private String descripcion;
}
