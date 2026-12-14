package pe.vidrieria.facturador.emision;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmisionDocumentoServiceTest {
    @Test void timeoutConsultaCdrAntesDeReenviarMismoDocumento() {
        EmisionPort port = mock(EmisionPort.class);
        var documento = new EmisionPort.Documento(UUID.randomUUID(), "ruc-01-F001-4.xml", new byte[]{3, 4});
        var emitida = new EmisionPort.Respuesta("0", "Aceptado", null, new byte[]{8}, true);
        when(port.enviarFactura(documento)).thenThrow(new EmisionTimeoutException("timeout", new RuntimeException()))
                .thenReturn(emitida);
        when(port.consultarCdrDocumento(documento)).thenReturn(null);
        assertSame(emitida, new EmisionDocumentoService(port).enviar(documento));
        InOrder orden = inOrder(port);
        orden.verify(port).enviarFactura(documento);
        orden.verify(port).consultarCdrDocumento(documento);
        orden.verify(port).enviarFactura(documento);
        verifyNoMoreInteractions(port);
    }

    @Test void timeoutConCdrAceptadoNoReenvia() {
        EmisionPort port = mock(EmisionPort.class);
        var documento = new EmisionPort.Documento(UUID.randomUUID(), "doc.xml", new byte[]{1});
        var cdr = new EmisionPort.Respuesta("0", "Aceptado", null, new byte[]{9}, true);
        when(port.enviarFactura(documento)).thenThrow(new EmisionTimeoutException("timeout", new RuntimeException()));
        when(port.consultarCdrDocumento(documento)).thenReturn(cdr);
        assertSame(cdr, new EmisionDocumentoService(port).enviar(documento));
        verify(port, times(1)).enviarFactura(documento);
        verify(port).consultarCdrDocumento(documento);
    }
}
