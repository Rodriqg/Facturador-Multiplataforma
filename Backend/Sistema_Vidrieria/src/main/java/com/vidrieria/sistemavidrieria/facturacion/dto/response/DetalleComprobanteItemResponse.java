package com.vidrieria.sistemavidrieria.facturacion.dto.response;

import lombok.*;

import java.math.BigDecimal;
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DetalleComprobanteItemResponse {
    private Long productoId;
    private Integer cantidad;
    private String descripcion;
    private BigDecimal subtotalItemConIgv;
}
