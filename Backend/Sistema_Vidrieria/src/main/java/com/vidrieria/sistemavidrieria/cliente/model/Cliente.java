package com.vidrieria.sistemavidrieria.cliente.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Cliente {
    @Id
    @GeneratedValue(strategy= GenerationType.SEQUENCE, generator = "cliente_seq")
    @SequenceGenerator(name = "cliente_seq", sequenceName = "cliente_seq", allocationSize = 1)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoDoc tipoDoc;

    @Column(nullable = false, unique = true, length = 11)
    private String numeroDoc;

    @Column(length = 12)
    private String telefono;

    private String direccion;

    @Column(unique = true, length = 100)
    private String correo;

    public Cliente(String nombre, TipoDoc tipoDoc, String numeroDoc){
        this.nombre = nombre;
        this.tipoDoc = tipoDoc;
        this.numeroDoc = numeroDoc;
    }

}
