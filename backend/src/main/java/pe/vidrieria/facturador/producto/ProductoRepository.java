package pe.vidrieria.facturador.producto;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, UUID> {
    @Query("""
        select p from Producto p
        where (:incluirInactivos = true or p.activo = true)
          and (:filtrarDesde = false or p.actualizadoEn >= :actualizadoDesde)
          and (:q = '' or lower(p.nombre) like lower(concat('%', :q, '%'))
               or lower(coalesce(p.codigo, '')) like lower(concat('%', :q, '%')))
        """)
    Page<Producto> buscar(@Param("q") String q,
                          @Param("actualizadoDesde") OffsetDateTime actualizadoDesde,
                          @Param("filtrarDesde") boolean filtrarDesde,
                          @Param("incluirInactivos") boolean incluirInactivos,
                          Pageable pageable);
}
