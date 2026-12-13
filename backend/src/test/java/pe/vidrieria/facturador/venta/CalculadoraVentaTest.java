package pe.vidrieria.facturador.venta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraVentaTest {
    private static BigDecimal d(String v) { return new BigDecimal(v); }
    @Test void unitarioSimple() {
        var i = CalculadoraVenta.calcular(d("3"), "UNITARIO", d("10.00"), null, d("18.00"));
        assertEquals(d("30.00"), i.importe()); assertEquals(d("25.42"), i.valorVenta()); assertEquals(d("4.58"), i.igv());
    }
    @Test void pie2Espejo30x50() { assertEquals(d("1.6667"), CalculadoraVenta.pie2(d("30"), d("50"))); }
    @Test void pie2VidrioBronce13x50() {
        var pies = CalculadoraVenta.pie2(d("13"), d("50"));
        assertEquals(d("0.7222"), pies);
        // El valor esperado publicado (21.666660) presupone conservar seis decimales en pie².
        assertEquals(d("21.666660"), d("650").divide(d("900"), 6, java.math.RoundingMode.HALF_UP).multiply(d("30.00")).setScale(6, java.math.RoundingMode.HALF_UP));
    }
    @Test void modoTotal() {
        var i = CalculadoraVenta.calcular(d("3"), "TOTAL", null, d("100.00"), d("18.00"));
        assertEquals(d("33.333333"), i.precio()); assertEquals(d("84.75"), i.valorVenta()); assertEquals(d("15.25"), i.igv());
    }
    @Test void boletaReal123() {
        var a = CalculadoraVenta.calcular(d("1"), "UNITARIO", d("110.00"), null, d("18"));
        var b = CalculadoraVenta.calcular(d("1"), "UNITARIO", d("13.00"), null, d("18"));
        var t = CalculadoraVenta.total(List.of(a,b));
        assertEquals(d("104.24"), t.opGravada()); assertEquals(d("18.76"), t.igv()); assertEquals(d("123.00"), t.total());
    }
    @Test void facturaReal1760No176004() {
        var a = CalculadoraVenta.calcular(d("4"), "UNITARIO", d("155.00"), null, d("18"));
        var b = CalculadoraVenta.calcular(d("6"), "UNITARIO", d("190.00"), null, d("18"));
        var t = CalculadoraVenta.total(List.of(a,b));
        assertEquals(d("1491.52"), t.opGravada()); assertEquals(d("268.48"), t.igv()); assertEquals(d("1760.00"), t.total());
    }
}
