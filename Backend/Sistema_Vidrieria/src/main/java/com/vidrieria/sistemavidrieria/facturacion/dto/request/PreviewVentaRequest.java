package com.vidrieria.sistemavidrieria.facturacion.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PreviewVentaRequest {
    @NotEmpty(message = "Debe incluir al menos un ítem")
    private List<DetalleComprobanteItemRequest> items;
}
