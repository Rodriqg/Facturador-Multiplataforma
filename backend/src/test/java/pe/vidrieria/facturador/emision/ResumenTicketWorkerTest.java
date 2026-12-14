package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;

class ResumenTicketWorkerTest {
    private final ResumenDiarioRepository repository = mock(ResumenDiarioRepository.class);
    private final EmisionPort sunat = mock(EmisionPort.class);

    @Test void ticketAceptadoSeConsultaYPersiste() {
        var row = trabajo("ENVIADO", "ticket-7");
        when(repository.reclamarVencidos()).thenReturn(List.of(row));
        var respuesta = new EmisionPort.Respuesta("0", "Aceptado", "ticket-7", new byte[]{1}, true);
        when(sunat.consultarResumen("ticket-7")).thenReturn(respuesta);
        new ResumenTicketWorker(repository, sunat).procesarPendientes();
        verify(sunat).consultarResumen("ticket-7");
        verify(repository).resultado(row.id(), "ACEPTADA", respuesta);
    }

    @Test void ticketRechazadoSePersisteComoRechazado() {
        var row = trabajo("CONSULTANDO", "ticket-8");
        when(repository.reclamarVencidos()).thenReturn(List.of(row));
        var respuesta = new EmisionPort.Respuesta("2001", "Rechazado", "ticket-8", new byte[]{2}, false);
        when(sunat.consultarResumen("ticket-8")).thenReturn(respuesta);
        new ResumenTicketWorker(repository, sunat).procesarPendientes();
        verify(repository).resultado(row.id(), "RECHAZADA", respuesta);
    }

    @Test void excepcionDeFormatoDelEmisorRequiereAtencionSinReconsulta() {
        var row = trabajo("CONSULTANDO", "ticket-9");
        when(repository.reclamarVencidos()).thenReturn(List.of(row));
        var respuesta = new EmisionPort.Respuesta("1100", "Excepción de formato", "ticket-9", null, false);
        when(sunat.consultarResumen("ticket-9")).thenReturn(respuesta);

        new ResumenTicketWorker(repository, sunat).procesarPendientes();

        verify(repository).resultado(row.id(), "REQUIERE_ATENCION", respuesta);
        verify(repository, never()).reintentar(any(), anyBoolean());
    }

    @Test void excepcionDeSunatSeProgramaConReintentoAcotado() {
        var row = trabajo("CONSULTANDO", "ticket-10");
        when(repository.reclamarVencidos()).thenReturn(List.of(row));
        var respuesta = new EmisionPort.Respuesta("0100", "Excepción temporal de SUNAT", "ticket-10", null, false);
        when(sunat.consultarResumen("ticket-10")).thenReturn(respuesta);

        new ResumenTicketWorker(repository, sunat).procesarPendientes();

        verify(repository).resultado(row.id(), "ENVIADO", respuesta);
    }

    @Test void envioGuardaTicketParaConsultaPosterior() {
        var row = trabajo("POR_ENVIAR", null);
        when(repository.reclamarVencidos()).thenReturn(List.of(row));
        var respuesta = new EmisionPort.Respuesta("98", "En proceso", "rc-ticket", null, false);
        when(sunat.enviarResumen(any())).thenReturn(respuesta);
        new ResumenTicketWorker(repository, sunat).procesarPendientes();
        verify(repository).enviado(row.id(), "rc-ticket", respuesta);
    }

    private ResumenDiarioRepository.Trabajo trabajo(String estado, String ticket) {
        return new ResumenDiarioRepository.Trabajo(UUID.randomUUID(), estado, ticket, "rc.xml", new byte[]{1});
    }
}
