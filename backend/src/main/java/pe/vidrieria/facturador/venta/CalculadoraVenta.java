package pe.vidrieria.facturador.venta;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Aritmética fiscal compartida por la vista previa y el registro. */
public final class CalculadoraVenta {
    private static final BigDecimal CIEN = new BigDecimal("100");
    private CalculadoraVenta() { }

    public static BigDecimal pie2(BigDecimal anchoCm, BigDecimal altoCm) {
        return anchoCm.multiply(altoCm).divide(new BigDecimal("900"), 4, RoundingMode.HALF_UP);
    }
    public static BigDecimal precioSugerido(BigDecimal ancho, BigDecimal alto, BigDecimal precioPie,
                                             BigDecimal paso, boolean frecuente) {
        BigDecimal bruto = pie2(ancho, alto).multiply(precioPie);
        BigDecimal unidades = bruto.divide(paso, 0, frecuente ? RoundingMode.FLOOR : RoundingMode.CEILING);
        return unidades.multiply(paso).setScale(2, RoundingMode.HALF_UP);
    }
    public static Item calcular(BigDecimal cantidad, String modo, BigDecimal precio, BigDecimal importe,
                                BigDecimal igvPorcentaje) {
        BigDecimal precioFinal;
        BigDecimal importeFinal;
        if ("TOTAL".equals(modo)) {
            importeFinal = importe.setScale(2, RoundingMode.HALF_UP);
            precioFinal = importeFinal.divide(cantidad, 6, RoundingMode.HALF_UP);
        } else {
            precioFinal = precio.setScale(6, RoundingMode.HALF_UP);
            importeFinal = cantidad.multiply(precioFinal).setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal divisor = BigDecimal.ONE.add(igvPorcentaje.divide(CIEN, 8, RoundingMode.HALF_UP));
        BigDecimal valor = importeFinal.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal igv = importeFinal.subtract(valor).setScale(2, RoundingMode.HALF_UP);
        BigDecimal valorUnitario = precioFinal.divide(divisor, 10, RoundingMode.HALF_UP);
        return new Item(precioFinal, valorUnitario, importeFinal, valor, igv);
    }
    public static Totales total(List<Item> items) {
        BigDecimal op = items.stream().map(Item::valorVenta).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tax = items.stream().map(Item::igv).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal gross = items.stream().map(Item::importe).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Totales(op.setScale(2), tax.setScale(2), gross.setScale(2));
    }
    public record Item(BigDecimal precio, BigDecimal valorUnitario, BigDecimal importe, BigDecimal valorVenta, BigDecimal igv) { }
    public record Totales(BigDecimal opGravada, BigDecimal igv, BigDecimal total) { }
}
