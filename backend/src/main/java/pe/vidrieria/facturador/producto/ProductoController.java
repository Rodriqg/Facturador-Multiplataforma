package pe.vidrieria.facturador.producto;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.vidrieria.facturador.comun.ConflictoException;
import pe.vidrieria.facturador.comun.Pagina;
import pe.vidrieria.facturador.comun.Paginacion;

@RestController
@RequestMapping("/api/v1/productos")
public class ProductoController {
    private final ProductoRepository repositorio;
    private final PrecioHistorialRepository historial;

    public ProductoController(ProductoRepository repositorio, PrecioHistorialRepository historial) {
        this.repositorio = repositorio;
        this.historial = historial;
    }

    @GetMapping
    public Pagina<ProductoDto> listar(@RequestParam(required = false) String q,
            @RequestParam(name = "actualizado_desde", required = false) OffsetDateTime actualizadoDesde,
            @RequestParam(name = "incluir_inactivos", defaultValue = "false") boolean incluirInactivos,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable paginacion = Paginacion.validar(page, size);
        OffsetDateTime desde = actualizadoDesde == null
            ? OffsetDateTime.parse("0001-01-01T00:00:00Z") : actualizadoDesde;
        Page<ProductoDto> resultados = repositorio.buscar(q == null ? "" : q, desde,
            actualizadoDesde != null, incluirInactivos, paginacion).map(ProductoDto::desde);
        return Pagina.desde(resultados);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ProductoDto> crear(@Valid @RequestBody ProductoNuevo nuevo) {
        var existente = repositorio.findById(nuevo.id());
        if (existente.isPresent()) {
            if (mismoContenido(existente.get(), nuevo)) {
                return ResponseEntity.ok(ProductoDto.desde(existente.get()));
            }
            throw new ConflictoException("El id ya existe con otro contenido");
        }
        Producto producto = repositorio.save(Producto.desde(nuevo));
        historial.save(new PrecioHistorial(producto.getId(), producto.getPrecioConIgv()));
        return ResponseEntity.status(HttpStatus.CREATED).body(ProductoDto.desde(producto));
    }

    @GetMapping("/{id}")
    public ProductoDto obtener(@PathVariable UUID id) {
        return ProductoDto.desde(buscar(id));
    }

    @PatchMapping("/{id}")
    @Transactional
    public ProductoDto cambiar(@PathVariable UUID id, @Valid @RequestBody ProductoCambios cambios) {
        if (cambios.vacio()) throw new IllegalArgumentException("Indique al menos un campo");
        Producto producto = buscar(id);
        BigDecimal precioAnterior = producto.getPrecioConIgv();
        producto.aplicar(cambios);
        Producto guardado = repositorio.save(producto);
        if (cambios.precioConIgv() != null
                && precioAnterior.compareTo(guardado.getPrecioConIgv()) != 0) {
            historial.save(new PrecioHistorial(guardado.getId(), guardado.getPrecioConIgv()));
        }
        return ProductoDto.desde(guardado);
    }

    private Producto buscar(UUID id) {
        return repositorio.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Producto no encontrado"));
    }

    private static boolean mismoContenido(Producto producto, ProductoNuevo dto) {
        return Objects.equals(producto.getCodigo(), dto.codigo())
            && Objects.equals(producto.getNombre(), dto.nombre())
            && producto.getTipoPrecio() == dto.tipoPrecio()
            && producto.getPrecioConIgv().compareTo(dto.precioConIgv()) == 0
            && producto.getUnidadSunat() == (dto.unidadSunat() == null
                ? UnidadSunat.UNIDAD : dto.unidadSunat());
    }
}
