package com.vidrieria.sistemavidrieria.cliente.dto.response;

import com.vidrieria.sistemavidrieria.cliente.model.TipoDoc;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClienteResponse {
    private Long id;
    private String nombre;
    private TipoDoc tipoDoc;
    private String numeroDoc;
    private String telefono;
    private String direccion;
    private String correo;
}
