package pe.vidrieria.facturador.consulta;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/consultas/documento") public class ConsultaDocumentoController { private final ConsultaDocumentoPort port; public ConsultaDocumentoController(ConsultaDocumentoPort p){port=p;} @GetMapping("/{tipo}/{numero}") Object consultar(@PathVariable String tipo,@PathVariable String numero){if(!tipo.matches("DNI|RUC")||!numero.matches("[0-9]{8}([0-9]{3})?"))throw new IllegalArgumentException("Tipo o n?mero de documento inv?lido");return port.consultar(tipo,numero);} }
