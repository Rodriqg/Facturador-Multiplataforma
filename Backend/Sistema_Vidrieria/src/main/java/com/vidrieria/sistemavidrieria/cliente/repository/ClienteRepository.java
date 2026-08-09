package com.vidrieria.sistemavidrieria.cliente.repository;

import com.vidrieria.sistemavidrieria.cliente.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByNumeroDoc(String numeroDoc);

    boolean existsByCorreo(String correo);
}
