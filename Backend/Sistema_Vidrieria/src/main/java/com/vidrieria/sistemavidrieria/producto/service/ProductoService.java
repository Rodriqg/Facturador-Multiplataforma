package com.vidrieria.sistemavidrieria.producto.service;

import com.vidrieria.sistemavidrieria.common.exception.ProductoNoEncontradoException;
import com.vidrieria.sistemavidrieria.producto.dto.request.*;
import com.vidrieria.sistemavidrieria.producto.dto.response.*;
import com.vidrieria.sistemavidrieria.producto.model.Producto;
import com.vidrieria.sistemavidrieria.producto.repository.ProductoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductoService {
    private ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    //POST REGISTRAR NUEVO PRODUCTO
    public Producto crearProducto(ProductoRequest request){
        Producto producto = new Producto();
        producto.setNombre(request.getNombre());
        producto.setUnidadMedida(request.getUnidadMedida());
        producto.setPrecioUnidadConIgv(request.getPrecioUnidadConIgv());
        producto.setDescripcion(request.getDescripcion());
        return productoRepository.save(producto);
    }

    //GET LISTAR CATÁLOGO DE PRODUCTOS
    public List<ProductoListItemDTO> listarProductos(){
        return productoRepository.findAll().stream()
                .map(producto -> new ProductoListItemDTO(
                        producto.getId(),
                        producto.getNombre(),
                        producto.getUnidadMedida(),
                        producto.getPrecioUnidadConIgv()
                ))
                .toList();
    }

    //GET INFORMACIÓN DE UN PRODUCTO
    public ProductoResponse listarInfoProducto(Long id){
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new ProductoNoEncontradoException("Producto no encontrado con id:" + id));

        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getUnidadMedida(),
                producto.getPrecioUnidadConIgv(),
                producto.getDescripcion()
        );
    }

    //PATCH MODIFICAR PRECIO DEL PRODUCTO
    public void modificarInfoProducto(ProductoPatchRequest request, Long id){
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new ProductoNoEncontradoException("Producto no encontrado con id:" + id));

        if(request.getPrecioUnidadConIgv() != null) producto.setPrecioUnidadConIgv(request.getPrecioUnidadConIgv());
        productoRepository.save(producto);
    }
}
