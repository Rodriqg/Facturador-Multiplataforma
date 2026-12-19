package pe.vidrieria.facturador.venta;

import java.util.Map;
import java.util.UUID;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ventas")
public class VentaController {
    private final VentaService ventas;
    private final JdbcTemplate jdbc;
    public VentaController(VentaService ventas, JdbcTemplate jdbc) { this.ventas=ventas; this.jdbc=jdbc; }
    @GetMapping public Map<String,Object> listar(@RequestParam(required=false) java.time.LocalDate desde,
            @RequestParam(required=false) java.time.LocalDate hasta, @RequestParam(required=false) String tipo,
            @RequestParam(required=false) String estado, @RequestParam(name="cliente_id",required=false) UUID clienteId,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size) {
        if(page<0 || size<1 || size>200) throw new IllegalArgumentException("Paginación inválida");
        String sql="select id from venta where (?::date is null or fecha_emision>=?) and (?::date is null or fecha_emision<=?) and (?::varchar is null or tipo=?) and (?::varchar is null or estado=?) and (?::uuid is null or cliente_id=?) order by creado_en desc limit ? offset ?";
        List<UUID> ids=jdbc.query(sql,(rs,n)->rs.getObject(1,UUID.class),desde,desde,hasta,hasta,tipo,tipo,estado,estado,clienteId,clienteId,size,(long)page*size);
        Integer total=jdbc.queryForObject("select count(*) from venta where (?::date is null or fecha_emision>=?) and (?::date is null or fecha_emision<=?) and (?::varchar is null or tipo=?) and (?::varchar is null or estado=?) and (?::uuid is null or cliente_id=?)",Integer.class,desde,desde,hasta,hasta,tipo,tipo,estado,estado,clienteId,clienteId);
        return Map.of("items",ids.stream().map(ventas::obtener).toList(),"total",total,"page",page,"size",size);
    }
    @PostMapping("/vista-previa") public Map<String,Object> vistaPrevia(@RequestBody VentaNueva venta) { return ventas.vistaPrevia(venta); }
    @PostMapping public ResponseEntity<Map<String,Object>> crear(@RequestBody VentaNueva venta) {
        var resultado=ventas.crear(venta);boolean creado=Boolean.TRUE.equals(resultado.remove("_creado"));
        return ResponseEntity.status(creado?HttpStatus.CREATED:HttpStatus.OK).body(resultado);
    }
    @GetMapping("/{id}") public Map<String,Object> obtener(@PathVariable UUID id) { return ventas.obtener(id); }
    @PostMapping("/{id}/convertir") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> convertir(@PathVariable UUID id,@RequestBody Conversion entrada) { return ventas.convertir(id,entrada.nuevoId(),entrada.tipo(),entrada.clienteId()); }
    /// `{id}` es el comprobante **que se modifica**, no la nota. Contrato: `openapi.yaml`
    /// `/ventas/{id}/nota-credito`.
    @PostMapping("/{id}/nota-credito")
    public ResponseEntity<Map<String,Object>> notaCredito(@PathVariable UUID id,@RequestBody NotaCreditoNueva nota) {
        var resultado=ventas.crearNotaCredito(id,nota);boolean creado=Boolean.TRUE.equals(resultado.remove("_creado"));
        return ResponseEntity.status(creado?HttpStatus.CREATED:HttpStatus.OK).body(resultado);
    }
    @PostMapping("/{id}/anular") @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public Map<String,Object> anular(@PathVariable UUID id,@RequestBody Motivo entrada) { ventas.obtener(id); throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"La anulación requiere el flujo E6/SUNAT y no está habilitada en E4"); }
    public record Conversion(UUID nuevoId,String tipo,UUID clienteId) { }
    public record Motivo(String motivo) { }
}
