package pe.vidrieria.facturador.consulta;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ConsultaDocumentoFalsa implements ConsultaDocumentoPort {
    @Override
    public Object consultar(String tipo, String numero) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
            "La consulta de documentos no está disponible");
    }
}
