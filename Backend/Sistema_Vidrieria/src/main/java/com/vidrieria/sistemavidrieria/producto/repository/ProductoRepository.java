package com.vidrieria.sistemavidrieria.producto.repository;

import com.vidrieria.sistemavidrieria.producto.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

}
