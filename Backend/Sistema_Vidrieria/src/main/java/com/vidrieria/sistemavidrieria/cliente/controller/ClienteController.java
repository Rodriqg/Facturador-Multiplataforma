package com.vidrieria.sistemavidrieria.cliente.controller;

import com.vidrieria.sistemavidrieria.cliente.dto.request.*;
import com.vidrieria.sistemavidrieria.cliente.dto.response.*;
import com.vidrieria.sistemavidrieria.cliente.service.ClienteService;
import com.vidrieria.sistemavidrieria.common.dto.OperacionResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/{empresa}")
public class ClienteController {
    private ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @PostMapping("/clientes")
    public ResponseEntity<OperacionResponse> crearCliente(
            @PathVariable String empresa,
            @Valid @RequestBody ClienteRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(new OperacionResponse("success", clienteService.crearCliente(request).getId()));
    }

    @GetMapping("/clientes")
    public ResponseEntity<List<ClienteListItemDTO>> listarClientes(
            @PathVariable String empresa){
        return ResponseEntity.status(HttpStatus.OK).body(clienteService.listarClientes());
    }

    @GetMapping("/clientes/{numeroDoc}")
    public ResponseEntity<ClienteResponse> infoCliente(
            @PathVariable String empresa,
            @PathVariable String numeroDoc){
        return ResponseEntity.status(HttpStatus.OK).body(clienteService.listarInfoCliente(numeroDoc));
    }

    @PatchMapping("/clientes/{id}")
    public ResponseEntity<OperacionResponse> actualizarCliente(
            @PathVariable String empresa,
            @PathVariable Long id,
            @Valid @RequestBody ClientePatchRequest request){
        clienteService.modificarDatosCliente(request, id);
        return ResponseEntity.status(HttpStatus.OK).body(new OperacionResponse("success", id));
    }
}
