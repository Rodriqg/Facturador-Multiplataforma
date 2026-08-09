package com.vidrieria.sistemavidrieria.facturacion.repository;

import com.vidrieria.sistemavidrieria.facturacion.model.DetalleComprobante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DetalleComprobanteRepository extends JpaRepository<DetalleComprobante, Long> {

    List<DetalleComprobante> findByComprobanteId(Long comprobanteId);
}
