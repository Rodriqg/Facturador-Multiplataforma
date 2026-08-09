package com.vidrieria.sistemavidrieria.facturacion.model;


import com.vidrieria.sistemavidrieria.facturacion.model.enums.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Cuota {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "cuota_seq")
    @SequenceGenerator(name = "cuota_seq", sequenceName = "cuota_seq", allocationSize = 1)
    private Long id;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false)
    private LocalDateTime fechaVencimiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCuota estado;

    private LocalDateTime fechaPago;

    @Enumerated(EnumType.STRING)
    private MetodoPago metodoPago;

    @ManyToOne
    @JoinColumn(name = "comprobante_id", nullable = false)
    private Comprobante comprobante;


    public Cuota(BigDecimal monto, LocalDateTime fechaVencimiento, EstadoCuota estado, Comprobante comprobante) {
        this.monto = monto;
        this.fechaVencimiento = fechaVencimiento;
        this.estado = estado;
        this.comprobante = comprobante;
    }
}
