package com.vidrieria.sistemavidrieria.cliente.dto.request;

import com.vidrieria.sistemavidrieria.cliente.model.TipoDoc;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClienteRequest {
    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotNull(message = "El tipo de documento es obligatorio")
    private TipoDoc tipoDoc;

    @NotBlank(message = "El número de documento es obligatorio")
    private String numeroDoc;
    private String telefono;
    private String direccion;
    private String correo;
}
