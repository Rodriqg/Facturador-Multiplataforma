package com.vidrieria.sistemavidrieria.cliente.dto.response;

import com.vidrieria.sistemavidrieria.cliente.model.TipoDoc;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClienteListItemDTO {
    private Long id;
    private String nombre;
    private TipoDoc tipoDoc;
    private String numeroDoc;
}
