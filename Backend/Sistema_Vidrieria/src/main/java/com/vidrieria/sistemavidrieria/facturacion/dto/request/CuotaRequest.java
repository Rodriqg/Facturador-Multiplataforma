package com.vidrieria.sistemavidrieria.facturacion.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CuotaRequest {
    @NotNull(message = "El monto de la cuota es obligatorio")
    private BigDecimal monto;

    @NotNull(message = "La fecha de vencimiento es obligatoria")
    private LocalDateTime fechaVencimiento;
}
