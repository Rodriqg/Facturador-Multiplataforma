package pe.vidrieria.facturador.producto;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "producto_precio_historial")
public class PrecioHistorial {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "producto_id", nullable = false)
    private UUID productoId;

    @Column(name = "precio_con_igv", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioConIgv;

    @Column(name = "vigente_desde", nullable = false)
    private OffsetDateTime vigenteDesde;

    protected PrecioHistorial() { }

    public PrecioHistorial(UUID productoId, BigDecimal precioConIgv) {
        this.productoId = productoId;
        this.precioConIgv = precioConIgv;
        this.vigenteDesde = OffsetDateTime.now();
    }
}
