package pe.vidrieria.facturador.consulta;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/consultas/documento")
public class ConsultaDocumentoController {
    private final ConsultaDocumentoPort consultaDocumento;

    public ConsultaDocumentoController(ConsultaDocumentoPort consultaDocumento) {
        this.consultaDocumento = consultaDocumento;
    }

    @GetMapping("/{tipo}/{numero}")
    public Object consultar(@PathVariable String tipo, @PathVariable String numero) {
        if (!tipo.matches("DNI|RUC") || !numero.matches("[0-9]{8}([0-9]{3})?")) {
            throw new IllegalArgumentException("Tipo o número de documento inválido");
        }
        return consultaDocumento.consultar(tipo, numero);
    }
}
