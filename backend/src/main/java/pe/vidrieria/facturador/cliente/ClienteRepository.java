package pe.vidrieria.facturador.cliente;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClienteRepository extends JpaRepository<Cliente, UUID> {
    @Query("""
        select c from Cliente c
        where (:incluirInactivos = true or c.activo = true)
          and (:filtrarDesde = false or c.actualizadoEn >= :actualizadoDesde)
          and (:q = '' or lower(c.nombre) like lower(concat('%', :q, '%'))
               or lower(coalesce(c.numeroDocumento, '')) like lower(concat('%', :q, '%')))
        """)
    Page<Cliente> buscar(@Param("q") String q,
                         @Param("actualizadoDesde") OffsetDateTime actualizadoDesde,
                         @Param("filtrarDesde") boolean filtrarDesde,
                         @Param("incluirInactivos") boolean incluirInactivos,
                         Pageable pageable);

    Optional<Cliente> findByTipoDocumentoAndNumeroDocumento(TipoDocumento tipoDocumento,
                                                             String numeroDocumento);
}
