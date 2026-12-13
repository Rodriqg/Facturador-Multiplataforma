package pe.vidrieria.facturador.consulta;
import org.springframework.stereotype.Component; import org.springframework.web.server.ResponseStatusException; import org.springframework.http.HttpStatus;
@Component public class ConsultaDocumentoFalsa implements ConsultaDocumentoPort { public Object consultar(String tipo,String numero){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"La consulta de documentos no est? disponible");} }
