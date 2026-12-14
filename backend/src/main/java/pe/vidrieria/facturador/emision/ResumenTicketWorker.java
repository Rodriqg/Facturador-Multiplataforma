package pe.vidrieria.facturador.emision;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "facturador.emision-adapter", havingValue = "sunat")
public class ResumenTicketWorker {
    private final ResumenDiarioRepository repository;
    private final EmisionPort emision;
    public ResumenTicketWorker(ResumenDiarioRepository repository, EmisionPort emision) {
        this.repository = repository; this.emision = emision;
    }

    @Scheduled(fixedDelayString = "${SUNAT_EMISION_POLLER_MS:30000}")
    public void procesarPendientes() {
        for (var trabajo : repository.reclamarVencidos()) {
            try {
                if (trabajo.estado().equals("POR_ENVIAR")) {
                    var respuesta = emision.enviarResumen(new EmisionPort.Resumen(trabajo.id(), null, 0,
                            trabajo.nombreArchivo(), trabajo.xmlFirmado(), java.util.List.of()));
                    if (respuesta.ticket() == null || respuesta.ticket().isBlank()) {
                        repository.reintentar(trabajo.id(), false);
                    } else repository.enviado(trabajo.id(), respuesta.ticket(), respuesta);
                } else {
                    var respuesta = emision.consultarResumen(trabajo.ticket());
                    String estado = estado(respuesta);
                    repository.resultado(trabajo.id(), estado, respuesta);
                }
            } catch (RuntimeException error) {
                repository.reintentar(trabajo.id(), !trabajo.estado().equals("POR_ENVIAR"));
            }
        }
    }

    private String estado(EmisionPort.Respuesta respuesta) {
        if (respuesta.aceptado()) return "ACEPTADA";
        try {
            int codigo = Integer.parseInt(respuesta.codigo());
            if (codigo >= 2000 && codigo < 4000) return "RECHAZADA";
            // SUNAT clasifica 0100-0999 y 1000-1999 como excepciones, no como CDR rechazada.
            // Las excepciones de formato del emisor requieren corregir el XML, no otra consulta.
            if (codigo >= 1000 && codigo < 2000) return "REQUIERE_ATENCION";
        } catch (RuntimeException ignored) { /* Respuesta sin código final: consultar de nuevo. */ }
        return "ENVIADO";
    }
}
