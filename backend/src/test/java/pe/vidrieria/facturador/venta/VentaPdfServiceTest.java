package pe.vidrieria.facturador.venta;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VentaPdfServiceTest {
    @Test
    void qrDeBoletaRealDelContratoRespetaLosCamposYElPipeFinal() {
        var datos=new VentaPdfService.DatosQr("20000000001","03","B001","1",new BigDecimal("18.76"),
                new BigDecimal("123.00"),LocalDate.of(2026,12,13),"1","12345678","dGVzdC1kaWdlc3Q=");

        assertEquals("20000000001|03|B001|1|18.76|123.00|2026-12-13|1|12345678|dGVzdC1kaWdlc3Q=|",
                VentaPdfService.contenidoQr(datos));
    }
}
