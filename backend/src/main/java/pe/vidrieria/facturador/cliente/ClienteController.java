package pe.vidrieria.facturador.cliente;

import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/clientes")
public class ClienteController {
    private final ClienteRepository repositorio;

    public ClienteController(ClienteRepository repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping
    public Pagina<ClienteDto> listar(@RequestParam(required = false) String q,
            @RequestParam(name = "actualizado_desde", required = false) OffsetDateTime actualizadoDesde,
            @RequestParam(name = "incluir_inactivos", defaultValue = "false") boolean incluirInactivos,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable paginacion = Paginacion.validar(page, size);
        OffsetDateTime desde = actualizadoDesde == null
            ? OffsetDateTime.parse("0001-01-01T00:00:00Z") : actualizadoDesde;
        Page<ClienteDto> resultados = repositorio.buscar(q == null ? "" : q, desde,
            actualizadoDesde != null, incluirInactivos, paginacion).map(ClienteDto::desde);
        return Pagina.desde(resultados);
    }

    @PostMapping
    public ResponseEntity<ClienteDto> crear(@Valid @RequestBody ClienteNuevo nuevo) {
        validarDocumento(nuevo.tipoDocumento(), nuevo.numeroDocumento());
        var existente = repositorio.findById(nuevo.id());
        if (existente.isPresent()) {
            if (mismoContenido(existente.get(), nuevo)) {
                return ResponseEntity.ok(ClienteDto.desde(existente.get()));
            }
            throw new ConflictoException("El id ya existe con otro contenido");
        }
        if (nuevo.tipoDocumento() != TipoDocumento.SIN_DOCUMENTO
                && repositorio.findByTipoDocumentoAndNumeroDocumento(
                    nuevo.tipoDocumento(), nuevo.numeroDocumento()).isPresent()) {
            throw new ConflictoException("El documento ya está registrado");
        }
        Cliente creado = repositorio.save(Cliente.desde(nuevo));
        return ResponseEntity.status(HttpStatus.CREATED).body(ClienteDto.desde(creado));
    }

    @GetMapping("/{id}")
    public ClienteDto obtener(@PathVariable UUID id) {
        return ClienteDto.desde(buscar(id));
    }

    @PatchMapping("/{id}")
    public ClienteDto cambiar(@PathVariable UUID id, @Valid @RequestBody ClienteCambios cambios) {
        if (cambios.vacio()) throw new IllegalArgumentException("Indique al menos un campo");
        Cliente cliente = buscar(id);
        cliente.aplicar(cambios);
        return ClienteDto.desde(repositorio.save(cliente));
    }

    private Cliente buscar(UUID id) {
        return repositorio.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Cliente no encontrado"));
    }

    private static void validarDocumento(TipoDocumento tipo, String numero) {
        if (tipo == TipoDocumento.SIN_DOCUMENTO) {
            if (numero != null) throw new IllegalArgumentException(
                "numero_documento debe ser null para SIN_DOCUMENTO");
            return;
        }
        if (numero == null) throw new IllegalArgumentException("numero_documento es obligatorio");
        if (tipo == TipoDocumento.DNI && !numero.matches("[0-9]{8}")) {
            throw new IllegalArgumentException("DNI debe tener 8 dígitos");
        }
        if (tipo == TipoDocumento.RUC && !RucValidador.valido(numero)) {
            throw new IllegalArgumentException("RUC inválido o dígito verificador incorrecto");
        }
        if (tipo == TipoDocumento.CE && (numero.isBlank() || numero.length() > 12)) {
            throw new IllegalArgumentException("CE inválido");
        }
    }

    private static boolean mismoContenido(Cliente cliente, ClienteNuevo dto) {
        return cliente.getTipoDocumento() == dto.tipoDocumento()
            && Objects.equals(cliente.getNumeroDocumento(), dto.numeroDocumento())
            && Objects.equals(cliente.getNombre(), dto.nombre())
            && Objects.equals(cliente.getDireccion(), dto.direccion())
            && cliente.isFrecuente() == Boolean.TRUE.equals(dto.frecuente())
            && Objects.equals(cliente.getTelefono(), dto.telefono())
            && Objects.equals(cliente.getCorreo(), dto.correo());
    }
}
