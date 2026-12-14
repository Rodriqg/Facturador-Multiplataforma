import 'package:decimal/decimal.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/core/calculos.dart';

void main() {
  test('pie cuadrado usa divisor 900 y redondea a 4', () {
    expect(
      round4(Decimal.parse('30'), Decimal.parse('50')).toString(),
      '1.6667',
    );
    expect(
      round4(Decimal.parse('13'), Decimal.parse('50')).toString(),
      '0.7222',
    );
  });

  test('precio sugerido redondea abajo para frecuente y arriba para nuevo', () {
    final frecuente = precioSugeridoPie2(
      anchoCm: Decimal.parse('13'),
      altoCm: Decimal.parse('50'),
      precioPie2: Decimal.parse('30.00'),
      redondeoPaso: Decimal.parse('1.00'),
      clienteFrecuente: true,
    );
    final nuevo = precioSugeridoPie2(
      anchoCm: Decimal.parse('13'),
      altoCm: Decimal.parse('50'),
      precioPie2: Decimal.parse('30.00'),
      redondeoPaso: Decimal.parse('1.00'),
      clienteFrecuente: false,
    );
    expect(frecuente, Decimal.parse('21.00'));
    expect(nuevo, Decimal.parse('22.00'));
  });

  test('unitario simple calcula importe, valor e IGV', () {
    final total = calcularTotales(
      importesConIgv: [redondear2(Decimal.parse('3') * Decimal.parse('10.00'))],
    );
    expect(total.total, Decimal.parse('30.00'));
    expect(total.opGravada, Decimal.parse('25.42'));
    expect(total.igv, Decimal.parse('4.58'));
  });

  test('boleta real y factura real mantienen los totales contractuales', () {
    final boleta = calcularTotales(
      importesConIgv: [
        Decimal.parse('110.00'),
        Decimal.parse('13.00'),
      ],
    );
    expect(boleta.opGravada, Decimal.parse('104.24'));
    expect(boleta.igv, Decimal.parse('18.76'));
    expect(boleta.total, Decimal.parse('123.00'));

    final factura = calcularTotales(
      importesConIgv: [
        Decimal.parse('620.00'),
        Decimal.parse('1140.00'),
      ],
    );
    expect(factura.opGravada, Decimal.parse('1491.52'));
    expect(factura.igv, Decimal.parse('268.48'));
    expect(factura.total, Decimal.parse('1760.00'));
  });

  test('totales 1760 dependen del importe de cada item, no del total global', () {
    final unaLinea = calcularTotales(
      importesConIgv: [Decimal.parse('1760.00')],
    );
    final dosLineas = calcularTotales(
      importesConIgv: [
        Decimal.parse('1000.00'),
        Decimal.parse('760.00'),
      ],
    );
    for (final total in [unaLinea, dosLineas]) {
      expect(total.opGravada, Decimal.parse('1491.53'));
      expect(total.igv, Decimal.parse('268.47'));
      expect(total.total, Decimal.parse('1760.00'));
    }
  });
}
