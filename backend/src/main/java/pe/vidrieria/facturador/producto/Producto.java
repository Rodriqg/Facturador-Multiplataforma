package pe.vidrieria.facturador.producto;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "producto")
public class Producto {
    @Id
    private UUID id;

    @Column(length = 30, unique = true)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_precio", nullable = false, length = 20)
    private TipoPrecio tipoPrecio;

    @Column(name = "precio_con_igv", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioConIgv;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidad_sunat", nullable = false, length = 20)
    private UnidadSunat unidadSunat = UnidadSunat.UNIDAD;

    @Enumerated(EnumType.STRING)
    @Column(name = "afectacion_igv", nullable = false, length = 20)
    private AfectacionIgv afectacionIgv = AfectacionIgv.GRAVADO;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private OffsetDateTime actualizadoEn;

    protected Producto() { }

    public static Producto desde(ProductoNuevo dto) {
        Producto producto = new Producto();
        producto.id = dto.id();
        producto.codigo = dto.codigo();
        producto.nombre = dto.nombre();
        producto.tipoPrecio = dto.tipoPrecio();
        producto.precioConIgv = dto.precioConIgv().setScale(2, java.math.RoundingMode.UNNECESSARY);
        if (dto.unidadSunat() != null) producto.unidadSunat = dto.unidadSunat();
        return producto;
    }

    @PrePersist
    void alCrear() {
        creadoEn = OffsetDateTime.now();
        actualizadoEn = creadoEn;
    }

    @PreUpdate
    void alActualizar() {
        actualizadoEn = OffsetDateTime.now();
    }

    public UUID getId() {
        return id;
    }
    public String getCodigo() {
        return codigo;
    }
    public String getNombre() {
        return nombre;
    }
    public TipoPrecio getTipoPrecio() {
        return tipoPrecio;
    }
    public BigDecimal getPrecioConIgv() {
        return precioConIgv;
    }
    public UnidadSunat getUnidadSunat() {
        return unidadSunat;
    }
    public AfectacionIgv getAfectacionIgv() {
        return afectacionIgv;
    }
    public boolean isActivo() {
        return activo;
    }
    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }
    public OffsetDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void aplicar(ProductoCambios cambios) {
        if (cambios.codigo() != null) codigo = cambios.codigo();
        if (cambios.nombre() != null) nombre = cambios.nombre();
        if (cambios.tipoPrecio() != null) tipoPrecio = cambios.tipoPrecio();
        if (cambios.precioConIgv() != null) {
            precioConIgv = cambios.precioConIgv().setScale(2, java.math.RoundingMode.UNNECESSARY);
        }
        if (cambios.unidadSunat() != null) unidadSunat = cambios.unidadSunat();
        if (cambios.activo() != null) activo = cambios.activo();
    }
}
