package com.vidrieria.sistemavidrieria.producto.dto.response;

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
public class ProductoListItemDTO {
    private Long id;
    private String nombre;
    private UnidadMedida unidadMedida;
    private BigDecimal precioUnidadConIgv;
}
