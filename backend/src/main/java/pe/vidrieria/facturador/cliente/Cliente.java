package pe.vidrieria.facturador.cliente;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "cliente")
public class Cliente {
    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, length = 20)
    private TipoDocumento tipoDocumento;

    @Column(name = "numero_documento", length = 12)
    private String numeroDocumento;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(length = 250)
    private String direccion;

    @Column(nullable = false)
    private boolean frecuente;

    @Column(length = 15)
    private String telefono;

    @Column(length = 100)
    private String correo;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false)
    private OffsetDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private OffsetDateTime actualizadoEn;

    protected Cliente() { }

    public static Cliente desde(ClienteNuevo dto) {
        Cliente cliente = new Cliente();
        cliente.id = dto.id();
        cliente.tipoDocumento = dto.tipoDocumento();
        cliente.numeroDocumento = dto.numeroDocumento();
        cliente.nombre = dto.nombre();
        cliente.direccion = dto.direccion();
        cliente.frecuente = Boolean.TRUE.equals(dto.frecuente());
        cliente.telefono = dto.telefono();
        cliente.correo = dto.correo();
        return cliente;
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
    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }
    public String getNumeroDocumento() {
        return numeroDocumento;
    }
    public String getNombre() {
        return nombre;
    }
    public String getDireccion() {
        return direccion;
    }
    public boolean isFrecuente() {
        return frecuente;
    }
    public String getTelefono() {
        return telefono;
    }
    public String getCorreo() {
        return correo;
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

    public void aplicar(ClienteCambios cambios) {
        if (cambios.nombre() != null) nombre = cambios.nombre();
        if (cambios.direccion() != null) direccion = cambios.direccion();
        if (cambios.telefono() != null) telefono = cambios.telefono();
        if (cambios.correo() != null) correo = cambios.correo();
        if (cambios.frecuente() != null) frecuente = cambios.frecuente();
        if (cambios.activo() != null) activo = cambios.activo();
    }
}
