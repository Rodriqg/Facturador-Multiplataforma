package pe.vidrieria.facturador.producto;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.OffsetDateTime; import java.util.UUID;
@Entity @Table(name="producto") public class Producto {
 @Id public UUID id; @Column(length=30,unique=true) public String codigo; @Column(nullable=false,length=150) public String nombre; @Column(name="tipo_precio",nullable=false,length=20) public String tipoPrecio; @Column(name="precio_con_igv",nullable=false,precision=12,scale=2) public BigDecimal precioConIgv; @Column(name="unidad_sunat",nullable=false,length=20) public String unidadSunat="UNIDAD"; @Column(name="afectacion_igv",nullable=false,length=20) public String afectacionIgv="GRAVADO"; @Column(nullable=false) public boolean activo=true; @Column(name="creado_en",nullable=false) public OffsetDateTime creadoEn; @Column(name="actualizado_en",nullable=false) public OffsetDateTime actualizadoEn;
 @PrePersist void crear(){creadoEn=OffsetDateTime.now();actualizadoEn=creadoEn;} @PreUpdate void actualizar(){actualizadoEn=OffsetDateTime.now();}
}
