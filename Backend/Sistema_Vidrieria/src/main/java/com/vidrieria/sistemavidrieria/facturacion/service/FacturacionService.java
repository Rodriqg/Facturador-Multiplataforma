package com.vidrieria.sistemavidrieria.facturacion.service;

import com.vidrieria.sistemavidrieria.cliente.model.Cliente;
import com.vidrieria.sistemavidrieria.cliente.repository.ClienteRepository;

import com.vidrieria.sistemavidrieria.common.exception.*;
import com.vidrieria.sistemavidrieria.facturacion.model.*;
import com.vidrieria.sistemavidrieria.facturacion.model.enums.*;
import com.vidrieria.sistemavidrieria.facturacion.repository.*;
import com.vidrieria.sistemavidrieria.facturacion.dto.request.*;
import com.vidrieria.sistemavidrieria.facturacion.dto.response.*;
import com.vidrieria.sistemavidrieria.producto.model.Producto;
import com.vidrieria.sistemavidrieria.producto.repository.ProductoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class FacturacionService {
    private ComprobanteRepository comprobanteRepository;
    private CuotaRepository cuotaRepository;
    private DetalleComprobanteRepository detalleComprobanteRepository;
    private ClienteRepository clienteRepository;
    private ProductoRepository productoRepository;

    public FacturacionService(ComprobanteRepository comprobanteRepository,
                              CuotaRepository cuotaRepository,
                              DetalleComprobanteRepository detalleComprobanteRepository,
                              ClienteRepository clienteRepository,
                              ProductoRepository productoRepository) {
        this.comprobanteRepository = comprobanteRepository;
        this.cuotaRepository = cuotaRepository;
        this.detalleComprobanteRepository = detalleComprobanteRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
    }

    //POST CREAR COMPROBANTE
    @Transactional
    public Comprobante crearComprobante(ComprobanteRequest request) {
        Cliente cliente = clienteRepository.findById(request.getClienteId()).
                orElseThrow(() -> new ClienteNoEncontradoException("Cliente no encontrado"));

        Comprobante comprobante = new Comprobante();
        comprobante.setTipoDocumento(request.getTipoDocumento());
        comprobante.setTipoPago(request.getTipoPago());
        comprobante.setEsDetraccion(request.isEsDetraccion());
        comprobante.setCliente(cliente);
        comprobante.setFechaCreacion(LocalDateTime.now());
        comprobante.setEstado(EstadoComprobante.EMITIDA);

        List<DetalleComprobante> detalles = request.getItems().stream()
                .map(itemRequest -> construirDetalle(itemRequest, comprobante))
                .toList();
        comprobante.setDetalles(detalles);

        BigDecimal total = detalles.stream()
                .map(DetalleComprobante::getSubtotalItemConIgv)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal subtotal = total.divide(new BigDecimal("1.18"), 2, RoundingMode.HALF_UP);

        BigDecimal igv = total.subtract(subtotal);

        comprobante.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        comprobante.setIgv(igv);
        comprobante.setTotal(total);

        List<Cuota> cuotas;
        if (comprobante.getTipoPago() == TipoPago.CONTADO){
            Cuota cuotaUnica = new Cuota();
            cuotaUnica.setMonto(total);
            cuotaUnica.setFechaVencimiento(comprobante.getFechaCreacion());
            cuotaUnica.setEstado(EstadoCuota.PENDIENTE);
            cuotaUnica.setComprobante(comprobante);
            cuotas = List.of(cuotaUnica);
        } else{
            if (request.getCuotas() == null || request.getCuotas().isEmpty()) {
                throw new DatosFaltantesException("Debe especificar al menos una cuota para pago a crédito");
            }

            BigDecimal sumaCuotas = request.getCuotas().stream()
                    .map(CuotaRequest::getMonto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (sumaCuotas.compareTo(total) != 0) {
                throw new DatosFaltantesException("La suma de las cuotas no coincide con el total");
            }

            cuotas = request.getCuotas().stream()
                    .map(cuotaRequest -> definirCuota(cuotaRequest, comprobante))
                    .toList();
        }
        comprobante.setCuotas(cuotas);
        return comprobanteRepository.save(comprobante);
    }

    private DetalleComprobante construirDetalle(DetalleComprobanteItemRequest itemRequest, Comprobante comprobante) {
        Producto producto = productoRepository.findById(itemRequest.getProductoId()).orElseThrow(() -> new ProductoNoEncontradoException("Producto no encontrado"));
        DetalleComprobante detalle = new DetalleComprobante();
        detalle.setProducto(producto);
        detalle.setComprobante(comprobante);
        if (itemRequest.getModoPrecio().equals(ModoPrecio.TOTAL)){
            detalle.setSubtotalItemConIgv(itemRequest.getPrecioConIgv());
            detalle.setPrecioUnitarioConIgv(itemRequest.getPrecioConIgv().divide(BigDecimal.valueOf(itemRequest.getCantidad()), 10, RoundingMode.HALF_UP));
        }else if (itemRequest.getModoPrecio().equals(ModoPrecio.UNITARIO)){
            detalle.setPrecioUnitarioConIgv(itemRequest.getPrecioConIgv());
            detalle.setSubtotalItemConIgv(itemRequest.getPrecioConIgv().multiply(BigDecimal.valueOf(itemRequest.getCantidad())));
        }
        detalle.setCantidad(itemRequest.getCantidad());
        if (itemRequest.getInfoExtra() != null)detalle.setInfoExtra(itemRequest.getInfoExtra());
        detalle.setPrecioUnitarioSinIgv(detalle.getPrecioUnitarioConIgv().divide(BigDecimal.valueOf(1.18), 10, RoundingMode.HALF_UP));
        detalle.setSubtotalItemSinIgv(detalle.getSubtotalItemConIgv().divide(BigDecimal.valueOf(1.18), 5, RoundingMode.HALF_UP));

        switch (producto.getUnidadMedida()){
            case PIE2:{
                if (itemRequest.getAltoCm() != null && itemRequest.getAnchoCm() != null){

                    detalle.setAnchoCm(itemRequest.getAnchoCm());
                    detalle.setAltoCm(itemRequest.getAltoCm());

                    BigDecimal areaPies2 = itemRequest.getAnchoCm().
                            multiply(itemRequest.getAltoCm()).
                            divide(BigDecimal.valueOf(900), 4, RoundingMode.HALF_UP);

                    detalle.setAreaPies2(areaPies2);
                    detalle.setCantidadMedida(areaPies2);
                    return detalle;
                }else{throw new DatosFaltantesException("Debes ingresar alto y ancho en cm.");}
            }
            case METRO:{
                if (itemRequest.getCantidadMedida() != null){
                    detalle.setCantidadMedida(itemRequest.getCantidadMedida());
                    return detalle;
                }else{throw new DatosFaltantesException("Debes ingresar la cantidad medida.");}
            }
            case UNIDAD:{
                detalle.setCantidadMedida(BigDecimal.valueOf(1));
                return detalle;
            }
            default:throw new DatosFaltantesException("Ingrese Unidad Medida.");
        }
    }

    private Cuota definirCuota(CuotaRequest cuotaRequest, Comprobante comprobante){
        Cuota cuota = new Cuota();
        cuota.setMonto(cuotaRequest.getMonto());
        cuota.setFechaVencimiento(cuotaRequest.getFechaVencimiento());
        cuota.setEstado(EstadoCuota.PENDIENTE);
        cuota.setComprobante(comprobante);
        return cuota;
    }

    //POST PREVIEW CALCULO DE FACTURA
    public PreviewVentaResponse calcularPreview(PreviewVentaRequest request){
        Comprobante comprobanteTemporal = new Comprobante();

        List<DetalleComprobante> detalles = request.getItems().stream()
                .map(itemRequest -> construirDetalle(itemRequest, comprobanteTemporal))
                .toList();

        BigDecimal total = detalles.stream()
                .map(DetalleComprobante::getSubtotalItemConIgv)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal subtotal = total.divide(new BigDecimal("1.18"), 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(subtotal);

        List<PreviewDetalleComprobanteItemResponse> itemsResponse = detalles.stream()
                .map(this::mapearItemPreview)
                .toList();

        PreviewVentaResponse response = new PreviewVentaResponse();
        response.setItems(itemsResponse);
        response.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        response.setIgv(igv);
        response.setTotal(total);
        return response;
    }

    private String generarDescripcion(DetalleComprobante detalle) {
        String nombre = detalle.getProducto().getNombre();

        return switch (detalle.getProducto().getUnidadMedida()) {
            case PIE2 -> nombre + " - " + detalle.getAreaPies2() + " pie2";
            case METRO -> nombre + " - " + detalle.getCantidadMedida() + " m";
            case UNIDAD -> nombre;
        };
    }

    private PreviewDetalleComprobanteItemResponse mapearItemPreview(DetalleComprobante detalle) {
        PreviewDetalleComprobanteItemResponse response = new PreviewDetalleComprobanteItemResponse();
        response.setProductoId(detalle.getProducto().getId());
        response.setCantidad(detalle.getCantidad());
        response.setAreaPies2(detalle.getAreaPies2());
        response.setCantidadMedida(detalle.getCantidadMedida());
        response.setPrecioUnitarioSinIgv(detalle.getPrecioUnitarioSinIgv());
        response.setSubtotalItemSinIgv(detalle.getSubtotalItemSinIgv());
        response.setSubtotalItemConIgv(detalle.getSubtotalItemConIgv());
        response.setDescripcion(generarDescripcion(detalle));
        return response;
    }

    //GET COMPROBANTES
    public List<ComprobanteListItemDTO> listarComprobantes(LocalDateTime inicio, LocalDateTime fin){
        return comprobanteRepository.listarConDatosCliente(inicio, fin);
    }

    //GET COMPROBANTE CON DETALLES
    @Transactional(readOnly = true)
    public ComprobanteResponse mostrarComprobante(Long id){
        Comprobante comprobante = comprobanteRepository.findById(id)
                .orElseThrow(() -> new ComprobanteNoEncontradoException("Comprobante no encontrado"));

        LocalDateTime fechaPago = comprobante.getEstado() == EstadoComprobante.PAGADA
                ? comprobante.getCuotas().stream()
                    .map(Cuota::getFechaPago)
                    .max(LocalDateTime::compareTo)
                    .orElse(null)
                :null;

        List<DetalleComprobanteItemResponse> items = comprobante.getDetalles().stream()
                .map(this::mapearItemResponse)
                .toList();

        List<CuotaResponse> cuotasResponse = comprobante.getCuotas().stream()
                .map(this::mapearCuotaResponse)
                .toList();

        ComprobanteResponse response = new ComprobanteResponse(
                comprobante.getId(),
                comprobante.getTipoDocumento(),
                comprobante.getFechaCreacion(),
                fechaPago,
                comprobante.getTotal(),
                comprobante.getEstado(),
                comprobante.getCliente().getNombre(),
                comprobante.getCliente().getTelefono(),
                comprobante.getCliente().getCorreo(),
                items,
                cuotasResponse
        );

        return response;
    }

    private DetalleComprobanteItemResponse mapearItemResponse(DetalleComprobante detalle) {
        DetalleComprobanteItemResponse response = new DetalleComprobanteItemResponse();
        response.setProductoId(detalle.getProducto().getId());
        response.setCantidad(detalle.getCantidad());
        response.setDescripcion(generarDescripcion(detalle));
        response.setSubtotalItemConIgv(detalle.getSubtotalItemConIgv());
        return response;
    }

    private CuotaResponse mapearCuotaResponse(Cuota cuota) {
        return new CuotaResponse(
                cuota.getId(), cuota.getMonto(), cuota.getFechaVencimiento(),
                cuota.getEstado(), cuota.getFechaPago(), cuota.getMetodoPago()
        );
    }

    //PATCH MODIFICAR ESTADO DE COMPROBANTE
    @Transactional
    public Comprobante modificarEstadoComprobante(Long id, EstadoComprobante estado){
        if (estado != EstadoComprobante.ANULADA) {
            throw new NoOptionPermittedException("Solo se permite anular un comprobante mediante este endpoint");
        }
        Comprobante comprobante = comprobanteRepository.findById(id)
                .orElseThrow(() -> new ComprobanteNoEncontradoException("Comprobante no encontrado"));

        if (comprobante.getEstado() == EstadoComprobante.ANULADA) {
            throw new NoOptionPermittedException("El comprobante ya se encuentra anulado");
        }
        if (comprobante.getEstado() == EstadoComprobante.PAGADA) {
            throw new NoOptionPermittedException("No se puede anular un comprobante ya pagado");
        }

        comprobante.setEstado(estado);
        return comprobanteRepository.save(comprobante);
    }

    //PATCH MODIFICAR ESTADO CUOTA
    @Transactional
    public Cuota modificarEstadoCuota(Long id, MetodoPago metodoPago){
        Cuota cuota = cuotaRepository.findById(id)
                .orElseThrow(() -> new CuotaNoEncontradaException("Cuota no encontrada"));

        if (cuota.getEstado() == EstadoCuota.PAGADA) {
            throw new NoOptionPermittedException("La cuota ya se encuentra pagada");
        }

        cuota.setEstado(EstadoCuota.PAGADA);
        cuota.setMetodoPago(metodoPago);
        cuota.setFechaPago(LocalDateTime.now());

        Cuota cuotaGuardada = cuotaRepository.save(cuota);
        Comprobante comprobante = cuota.getComprobante();
        boolean todasPagadas = comprobante.getCuotas().stream()
                .allMatch(c -> c.getEstado() == EstadoCuota.PAGADA);

        if (todasPagadas) {
            comprobante.setEstado(EstadoComprobante.PAGADA);
            comprobanteRepository.save(comprobante);
        }
        return cuotaGuardada;
    }
}
