package pe.vidrieria.facturador.emision;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "facturador.emision-adapter", havingValue = "falsa", matchIfMissing = true)
public class EmisionFalsa implements EmisionPort {
    @Override public Respuesta enviarFactura(Documento documento) {
        return new Respuesta("MOCK", "Respuesta simulada; no se contactó SUNAT", null, null, true);
    }
    @Override public Respuesta enviarResumen(Resumen resumen) {
        return new Respuesta("MOCK", "Resumen simulado; no se contactó SUNAT", "MOCK-" + resumen.id(), null, false);
    }
    @Override public Respuesta consultarResumen(String ticket) {
        return new Respuesta("MOCK", "Consulta de ticket simulada; no se contactó SUNAT", ticket, null, true);
    }
}
