package com.vidrieria.sistemavidrieria.facturacion.dto.response;

import com.vidrieria.sistemavidrieria.facturacion.model.enums.EstadoComprobante;
import com.vidrieria.sistemavidrieria.facturacion.model.enums.TipoDocumento;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ComprobanteListItemDTO {
    private Long id;
    private TipoDocumento tipoDocumento;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaPago;
    private BigDecimal total;
    private EstadoComprobante estado;
    private String nombreCliente;
    private String telefono;
    private String correo;
}
