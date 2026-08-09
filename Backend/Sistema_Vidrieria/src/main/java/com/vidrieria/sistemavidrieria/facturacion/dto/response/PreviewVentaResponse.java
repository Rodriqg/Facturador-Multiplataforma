package com.vidrieria.sistemavidrieria.facturacion.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PreviewVentaResponse {
    private List<PreviewDetalleComprobanteItemResponse> items;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
}
