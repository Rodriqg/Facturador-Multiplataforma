package com.vidrieria.sistemavidrieria.producto.dto.request;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductoPatchRequest {
    private BigDecimal precioUnidadConIgv;
}
