package com.vidrieria.sistemavidrieria.facturacion.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PreviewDetalleComprobanteItemResponse {
    private Long productoId;
    private Integer cantidad;
    private BigDecimal areaPies2;
    private BigDecimal cantidadMedida;
    private BigDecimal precioUnitarioSinIgv;
    private BigDecimal subtotalItemSinIgv;
    private BigDecimal subtotalItemConIgv;
    private String descripcion;
}
