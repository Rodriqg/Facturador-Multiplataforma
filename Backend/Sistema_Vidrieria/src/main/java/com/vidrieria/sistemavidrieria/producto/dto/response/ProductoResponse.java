package com.vidrieria.sistemavidrieria.producto.dto.response;

import com.vidrieria.sistemavidrieria.producto.model.UnidadMedida;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductoResponse {
    private Long id;
    private String nombre;
    private UnidadMedida unidadMedida;
    private BigDecimal precioUnidadConIgv;
    private String descripcion;
}
