package com.vidrieria.sistemavidrieria.facturacion.dto.request;

import com.vidrieria.sistemavidrieria.facturacion.model.enums.MetodoPago;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CuotaPatchRequest {
    private MetodoPago metodoPago;
}
