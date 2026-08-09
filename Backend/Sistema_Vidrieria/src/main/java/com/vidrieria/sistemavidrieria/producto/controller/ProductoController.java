package com.vidrieria.sistemavidrieria.producto.controller;

import com.vidrieria.sistemavidrieria.common.dto.OperacionResponse;
import com.vidrieria.sistemavidrieria.producto.dto.request.ProductoPatchRequest;
import com.vidrieria.sistemavidrieria.producto.dto.request.ProductoRequest;
import com.vidrieria.sistemavidrieria.producto.dto.response.ProductoListItemDTO;
import com.vidrieria.sistemavidrieria.producto.dto.response.ProductoResponse;
import com.vidrieria.sistemavidrieria.producto.model.Producto;
import com.vidrieria.sistemavidrieria.producto.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/{empresa}")
public class ProductoController {
    private ProductoService productoService;
    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @PostMapping("/productos")
    public ResponseEntity<OperacionResponse> crearProducto(
            @PathVariable String empresa,
            @Valid @RequestBody ProductoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new OperacionResponse("success", productoService.crearProducto(request).getId()));
    }

    @GetMapping("/productos")
    public ResponseEntity<List<ProductoListItemDTO>> obtenerProductos(
            @PathVariable String empresa) {
        return ResponseEntity.status(HttpStatus.OK).body(productoService.listarProductos());
    }

    @GetMapping("/productos/{id}")
    public ResponseEntity<ProductoResponse> infoProducto(
            @PathVariable String empresa,
            @PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(productoService.listarInfoProducto(id));
    }

    @PatchMapping("/productos/{id}")
    public ResponseEntity<OperacionResponse> modificarProducto(
            @PathVariable String empresa,
            @PathVariable Long id,
            @Valid @RequestBody ProductoPatchRequest request) {
        productoService.modificarInfoProducto(request, id);
        return ResponseEntity.status(HttpStatus.OK).body(new OperacionResponse("success", id));
    }
}
