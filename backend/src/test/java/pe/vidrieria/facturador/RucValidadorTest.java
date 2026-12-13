package pe.vidrieria.facturador.cliente;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class RucValidadorTest { @Test void validaDigitoVerificador(){assertTrue(RucValidador.valido("20100070970"));assertFalse(RucValidador.valido("20100070971"));assertFalse(RucValidador.valido("123"));} }
