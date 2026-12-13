package pe.vidrieria.facturador.cliente;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RucValidadorTest {
    @Test
    void validaDigitoVerificador() {
        assertTrue(RucValidador.valido("20100070970"));
        assertFalse(RucValidador.valido("20100070971"));
        assertFalse(RucValidador.valido("123"));
    }
}
