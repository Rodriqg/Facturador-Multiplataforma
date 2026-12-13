package pe.vidrieria.facturador.producto;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrecioHistorialRepository extends JpaRepository<PrecioHistorial, Long> {
    long countByProductoId(UUID productoId);
}
