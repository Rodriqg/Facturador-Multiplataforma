package com.vidrieria.sistemavidrieria.facturacion.dto.request;

import com.vidrieria.sistemavidrieria.facturacion.model.enums.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ComprobanteRequest {
    @NotNull(message = "El tipo de documento es obligatorio")
    private TipoDocumento tipoDocumento;

    @NotNull(message = "El tipo de pago es obligatorio")
    private TipoPago tipoPago;

    private boolean esDetraccion;

    @NotNull(message = "El id de cliente es obligatorio")
    private Long clienteId;

    private List<DetalleComprobanteItemRequest> items;
    private List<CuotaRequest> cuotas;
}
