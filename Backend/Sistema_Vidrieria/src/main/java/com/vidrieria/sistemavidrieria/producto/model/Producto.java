package com.vidrieria.sistemavidrieria.producto.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "producto_seq")
    @SequenceGenerator(name = "producto_seq", sequenceName = "producto_seq", allocationSize = 1)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UnidadMedida unidadMedida;

    @Column(precision = 10, scale = 5)
    private BigDecimal precioUnidadConIgv;

    @Column(length = 150)
    private String descripcion;

    public Producto(String nombre, UnidadMedida unidadMedidad, BigDecimal precioUnidadConIgv) {
        this.nombre = nombre;
        this.unidadMedida = unidadMedidad;
        this.precioUnidadConIgv = precioUnidadConIgv;
    }
}
