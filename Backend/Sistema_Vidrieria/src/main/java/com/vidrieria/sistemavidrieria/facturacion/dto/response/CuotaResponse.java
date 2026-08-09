package com.vidrieria.sistemavidrieria.facturacion.dto.response;

import com.vidrieria.sistemavidrieria.facturacion.model.enums.EstadoCuota;
import com.vidrieria.sistemavidrieria.facturacion.model.enums.MetodoPago;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CuotaResponse {
    private Long id;
    private BigDecimal monto;
    private LocalDateTime fechaVencimiento;
    private EstadoCuota estado;
    private LocalDateTime fechaPago;
    private MetodoPago metodoPago;
}