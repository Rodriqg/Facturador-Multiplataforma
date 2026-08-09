package com.vidrieria.sistemavidrieria.facturacion.dto.request;

import com.vidrieria.sistemavidrieria.facturacion.model.enums.EstadoComprobante;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ComprobantePatchRequest {
    private EstadoComprobante estado;
}
