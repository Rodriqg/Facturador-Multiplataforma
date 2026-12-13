package pe.vidrieria.facturador.cliente;
import jakarta.persistence.*; import java.time.OffsetDateTime; import java.util.UUID;
@Entity @Table(name="cliente") public class Cliente {
 @Id public UUID id; @Column(name="tipo_documento",nullable=false,length=20) public String tipoDocumento; @Column(name="numero_documento",nullable=false,length=12) public String numeroDocumento; @Column(nullable=false,length=200) public String nombre; @Column(length=250) public String direccion; @Column(nullable=false) public boolean frecuente; @Column(length=15) public String telefono; @Column(length=100) public String correo; @Column(nullable=false) public boolean activo=true; @Column(name="creado_en",nullable=false) public OffsetDateTime creadoEn; @Column(name="actualizado_en",nullable=false) public OffsetDateTime actualizadoEn;
 @PrePersist void crear(){creadoEn=OffsetDateTime.now();actualizadoEn=creadoEn;} @PreUpdate void actualizar(){actualizadoEn=OffsetDateTime.now();}
}
