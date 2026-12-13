package pe.vidrieria.facturador.producto;
import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.time.OffsetDateTime; import java.util.*;
public interface ProductoRepository extends JpaRepository<Producto,UUID> {
 @Query("select p from Producto p where (:inactivos=true or p.activo=true) and (:desde is null or p.actualizadoEn >= :desde) and (:q is null or lower(p.nombre) like lower(concat('%',:q,'%')) or lower(p.codigo) like lower(concat('%',:q,'%')))") List<Producto> buscar(@Param("q") String q,@Param("desde") OffsetDateTime desde,@Param("inactivos") boolean inactivos);
}
