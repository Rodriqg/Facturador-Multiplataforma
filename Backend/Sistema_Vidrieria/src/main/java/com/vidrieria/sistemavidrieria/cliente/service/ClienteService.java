package com.vidrieria.sistemavidrieria.cliente.service;

import com.vidrieria.sistemavidrieria.cliente.model.Cliente;

import com.vidrieria.sistemavidrieria.common.exception.ClienteNoEncontradoException;
import com.vidrieria.sistemavidrieria.common.exception.CorreoDuplicadoException;
import org.springframework.stereotype.Service;
import com.vidrieria.sistemavidrieria.cliente.dto.request.*;
import com.vidrieria.sistemavidrieria.cliente.dto.response.*;
import com.vidrieria.sistemavidrieria.cliente.repository.*;

import java.util.List;
import java.util.Optional;


@Service
public class ClienteService {
    private ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    //POST CREAR CLIENTE
    public Cliente crearCliente(ClienteRequest request){
        Cliente cliente = new Cliente();
        cliente.setNombre(request.getNombre());
        cliente.setTipoDoc(request.getTipoDoc());
        if (clienteRepository.findByNumeroDoc(request.getNumeroDoc()).isPresent()){
            throw new ClienteNoEncontradoException("Cliente Ya existe");
        }
        cliente.setNumeroDoc(request.getNumeroDoc());
        cliente.setTelefono(request.getTelefono());
        cliente.setDireccion(request.getDireccion());
        if (clienteRepository.existsByCorreo(request.getCorreo())){
            throw new ClienteNoEncontradoException("Correo ya existe");
        }
        cliente.setCorreo(request.getCorreo());
        return clienteRepository.save(cliente);
    }

    //GET OBTENER LISTA DE CLIENTES
    public List<ClienteListItemDTO> listarClientes(){
        return clienteRepository.findAll().stream()
                .map(cliente -> new ClienteListItemDTO(
                        cliente.getId(),
                        cliente.getNombre(),
                        cliente.getTipoDoc(),
                        cliente.getNumeroDoc()
                ))
                .toList();
    }

    //GET OBTENER CLIENTE POR NUMERO_DOC
    public ClienteResponse listarInfoCliente(String numeroDoc){
        Cliente cliente = clienteRepository.findByNumeroDoc(numeroDoc)
                .orElseThrow(() -> new ClienteNoEncontradoException("Cliente no encontrado con numeroDoc:" + numeroDoc));

        return new ClienteResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getTipoDoc(),
                cliente.getNumeroDoc(),
                cliente.getTelefono(),
                cliente.getDireccion(),
                cliente.getCorreo()
        );
    }

    //PATCH MODIFICAR INFORMACIÓN DE UN CLIENTE
    public void modificarDatosCliente(ClientePatchRequest request, Long id){
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ClienteNoEncontradoException("Cliente no encontrado con el id:" + id));

        if(request.getTelefono() != null) cliente.setTelefono(request.getTelefono());
        if(request.getDireccion() != null) cliente.setDireccion(request.getDireccion());
        if(request.getCorreo() != null && !request.getCorreo().equals(cliente.getCorreo())){
            if (clienteRepository.existsByCorreo(request.getCorreo())) {
                throw new CorreoDuplicadoException("Ya existe un cliente registrado con ese correo");
            }
            cliente.setCorreo(request.getCorreo());
        }

        clienteRepository.save(cliente);
    }
}
