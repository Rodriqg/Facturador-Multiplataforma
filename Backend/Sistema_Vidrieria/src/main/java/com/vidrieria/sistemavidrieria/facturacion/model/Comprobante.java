package com.vidrieria.sistemavidrieria.facturacion.model;

import com.vidrieria.sistemavidrieria.cliente.model.Cliente;
import com.vidrieria.sistemavidrieria.facturacion.model.enums.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"serie", "correlativo"}))
@Getter
@Setter
@NoArgsConstructor
public class Comprobante {
    @Id
    @GeneratedValue(strategy= GenerationType.SEQUENCE, generator = "comprobante_seq")
    @SequenceGenerator(name = "comprobante_seq", sequenceName = "comprobante_seq", allocationSize = 1)
    private Long id;

    private String serie;
    private Integer correlativo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoPago tipoPago;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoDocumento tipoDocumento;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal igv;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoComprobante estado;

    @Column(nullable = false)
    private boolean esDetraccion;

    @Column(length = 100)
    private String cuentaDetraccion;

    @ManyToOne
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @OneToMany(mappedBy = "comprobante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleComprobante> detalles;

    @OneToMany(mappedBy = "comprobante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Cuota> cuotas;
}
