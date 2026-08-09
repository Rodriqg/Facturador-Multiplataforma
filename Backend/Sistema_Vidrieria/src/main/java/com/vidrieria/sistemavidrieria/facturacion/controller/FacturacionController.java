package com.vidrieria.sistemavidrieria.facturacion.controller;

import com.vidrieria.sistemavidrieria.common.dto.OperacionResponse;
import com.vidrieria.sistemavidrieria.facturacion.dto.request.ComprobantePatchRequest;
import com.vidrieria.sistemavidrieria.facturacion.dto.request.ComprobanteRequest;
import com.vidrieria.sistemavidrieria.facturacion.dto.request.CuotaPatchRequest;
import com.vidrieria.sistemavidrieria.facturacion.dto.request.PreviewVentaRequest;
import com.vidrieria.sistemavidrieria.facturacion.dto.response.*;
import com.vidrieria.sistemavidrieria.facturacion.model.Comprobante;
import com.vidrieria.sistemavidrieria.facturacion.service.FacturacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/{empresa}/facturacion")
public class FacturacionController {
    private FacturacionService facturacionService;

    FacturacionController(FacturacionService facturaService) {
        this.facturacionService = facturaService;
    }

    @PostMapping("/comprobante")
    public ResponseEntity<ComprobanteCreadoResponse> crear(
            @PathVariable String empresa,
            @Valid @RequestBody ComprobanteRequest request) {
        Comprobante comprobante = facturacionService.crearComprobante(request);
        ComprobanteCreadoResponse response = new ComprobanteCreadoResponse(
                "success",
                comprobante.getId(),
                comprobante.getFechaCreacion()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/calcular")
    public ResponseEntity<PreviewVentaResponse> previsualizar(
            @PathVariable String empresa,
            @Valid @RequestBody PreviewVentaRequest request){
        PreviewVentaResponse response = facturacionService.calcularPreview(request);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/comprobantes")
    public ResponseEntity<List<ComprobanteListItemDTO>> obtenerComprobantes(
            @PathVariable String empresa,
            @RequestParam LocalDateTime inicio,
            @RequestParam LocalDateTime fin){
        return ResponseEntity.status(HttpStatus.OK).body(facturacionService.listarComprobantes(inicio, fin));
    }

    @GetMapping("/comprobante/{id}")
    public ResponseEntity<ComprobanteResponse> obtenerComprobante(
            @PathVariable String empresa,
            @PathVariable Long id){
        return ResponseEntity.status(HttpStatus.OK).body(facturacionService.mostrarComprobante(id));
    }

    @PatchMapping("/comprobante/{id}/estado")
    public ResponseEntity<OperacionResponse> actualizarEstadoComprobante(
            @PathVariable String empresa,
            @PathVariable Long id,
            @Valid @RequestBody ComprobantePatchRequest request){
        Comprobante comprobante = facturacionService.modificarEstadoComprobante(id, request.getEstado());
        OperacionResponse response =  new OperacionResponse(
                "success",
                comprobante.getId()
        );
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PatchMapping("/comprobante/{ventaId}/cuota/{id}/pagar")
    public ResponseEntity<OperacionResponse> actualizarEstadoCuota(
            @PathVariable String empresa,
            @PathVariable Long ventaId,
            @PathVariable Long id,
            @Valid @RequestBody CuotaPatchRequest request) {
        return ResponseEntity.status(HttpStatus.OK).body(new OperacionResponse("success", facturacionService.modificarEstadoCuota(id, request.getMetodoPago()).getId()));
    }

}
