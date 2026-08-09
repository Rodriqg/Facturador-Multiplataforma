package com.vidrieria.sistemavidrieria.facturacion.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ComprobanteCreadoResponse {
    private String status;
    private Long id;
    private LocalDateTime fechaEmision;
}
