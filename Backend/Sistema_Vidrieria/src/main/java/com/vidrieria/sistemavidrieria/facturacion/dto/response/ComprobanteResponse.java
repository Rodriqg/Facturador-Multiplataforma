package com.vidrieria.sistemavidrieria.facturacion.dto.response;

import com.vidrieria.sistemavidrieria.facturacion.model.enums.EstadoComprobante;
import com.vidrieria.sistemavidrieria.facturacion.model.enums.TipoDocumento;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ComprobanteResponse {
    private Long id;
    private TipoDocumento tipoDocumento;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaPago;
    private BigDecimal total;
    private EstadoComprobante estado;
    private String clienteNombre;
    private String telefono;
    private String correo;
    private List<DetalleComprobanteItemResponse> items;
    private List<CuotaResponse> cuotas;
}
