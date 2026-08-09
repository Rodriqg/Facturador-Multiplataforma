package com.vidrieria.sistemavidrieria.facturacion.repository;

import com.vidrieria.sistemavidrieria.facturacion.dto.response.ComprobanteListItemDTO;
import com.vidrieria.sistemavidrieria.facturacion.model.Comprobante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface ComprobanteRepository extends JpaRepository<Comprobante, Long> {

    @Query("""
        SELECT new com.vidrieria.sistemavidrieria.facturacion.dto.response.ComprobanteListItemDTO(
            c.id, c.tipoDocumento, c.fechaCreacion,
            CASE WHEN c.estado = com.vidrieria.sistemavidrieria.facturacion.model.enums.EstadoComprobante.PAGADA
                 THEN MAX(cu.fechaPago) ELSE NULL END,
            c.total, c.estado, cl.nombre, cl.telefono, cl.correo
        )
        FROM Comprobante c
        JOIN c.cliente cl
        LEFT JOIN c.cuotas cu
        WHERE c.fechaCreacion BETWEEN :inicio AND :fin
        GROUP BY c.id, c.tipoDocumento, c.fechaCreacion, c.total, c.estado, cl.nombre, cl.telefono, cl.correo
    """)
    List<ComprobanteListItemDTO> listarConDatosCliente(LocalDateTime inicio, LocalDateTime fin);

}
