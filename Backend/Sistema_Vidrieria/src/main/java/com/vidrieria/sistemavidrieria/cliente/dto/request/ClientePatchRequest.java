package com.vidrieria.sistemavidrieria.cliente.dto.request;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClientePatchRequest {
    private String telefono;
    private String direccion;
    private String correo;
}
