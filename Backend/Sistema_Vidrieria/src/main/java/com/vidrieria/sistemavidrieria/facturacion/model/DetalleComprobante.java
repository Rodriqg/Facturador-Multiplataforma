package com.vidrieria.sistemavidrieria.facturacion.model;

import com.vidrieria.sistemavidrieria.producto.model.Producto;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetalleComprobante {
    @Id
    @GeneratedValue(strategy= GenerationType.SEQUENCE, generator = "detalle_comprobante_seq")
    @SequenceGenerator(name = "detalle_comprobante_seq", sequenceName = "detalle_comprobante_seq", allocationSize = 1)
    private Long id;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false, precision = 10, scale = 5)
    private BigDecimal precioUnitarioConIgv;

    @Column(nullable = false, precision = 10, scale = 5)
    private BigDecimal precioUnitarioSinIgv;

    @Column(precision = 10, scale = 4)
    private BigDecimal cantidadMedida;

    @Column(precision = 10, scale = 4)
    private BigDecimal anchoCm;

    @Column(precision = 10, scale = 4)
    private BigDecimal altoCm;

    @Column(precision = 10, scale = 4)
    private BigDecimal areaPies2;

    @Column(length = 100)
    private String infoExtra;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotalItemSinIgv;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotalItemConIgv;

    @ManyToOne
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @ManyToOne
    @JoinColumn(name = "comprobante_id", nullable = false)
    private Comprobante comprobante;

}
