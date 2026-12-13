package pe.vidrieria.facturador.cliente;
import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.time.OffsetDateTime; import java.util.*;
public interface ClienteRepository extends JpaRepository<Cliente,UUID> {
 @Query("select c from Cliente c where (:inactivos=true or c.activo=true) and (:desde is null or c.actualizadoEn >= :desde) and (:q is null or lower(c.nombre) like lower(concat('%',:q,'%')) or lower(c.numeroDocumento) like lower(concat('%',:q,'%')))") List<Cliente> buscar(@Param("q") String q,@Param("desde") OffsetDateTime desde,@Param("inactivos") boolean inactivos);
 boolean existsByTipoDocumentoAndNumeroDocumentoAndIdNot(String tipo,String numero,UUID id);
}
