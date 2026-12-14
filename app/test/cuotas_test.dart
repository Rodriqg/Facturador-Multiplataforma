import 'package:decimal/decimal.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/core/calculos.dart';
import 'package:facturador/core/modelos.dart';

void main() {
  Decimal sumar(Iterable<Decimal> montos) =>
      montos.fold(Decimal.zero, (suma, monto) => suma + monto);

  test('reparte 211.00 en tres cuotas y la suma es exacta', () {
    final montos = repartirMontosCuotas(Decimal.parse('211.00'), 3);

    expect(montos, [
      Decimal.parse('70.33'),
      Decimal.parse('70.33'),
      Decimal.parse('70.34'),
    ]);
    expect(sumar(montos), Decimal.parse('211.00'));
  });

  test('reparte un monto divisible sin diferencia', () {
    final montos = repartirMontosCuotas(Decimal.parse('300.00'), 3);

    expect(montos, List.filled(3, Decimal.parse('100.00')));
    expect(sumar(montos), Decimal.parse('300.00'));
  });

  test('calcula otros montos y cantidades de cuotas', () {
    final cien = repartirMontosCuotas(Decimal.parse('100.00'), 3);
    final doscientosOnce = repartirMontosCuotas(Decimal.parse('211.00'), 4);

    expect(cien, [
      Decimal.parse('33.33'),
      Decimal.parse('33.33'),
      Decimal.parse('33.34'),
    ]);
    expect(sumar(cien), Decimal.parse('100.00'));
    expect(doscientosOnce.length, 4);
    expect(sumar(doscientosOnce), Decimal.parse('211.00'));
  });

  test('la venta crédito serializa cuotas con montos exactos', () {
    final total = Decimal.parse('211.00');
    final montos = repartirMontosCuotas(total, 3);
    final venta = VentaNueva(
      id: 'venta-1',
      tipo: TipoVenta.BOLETA,
      clienteId: 'cliente-1',
      formaPago: FormaPago.CREDITO,
      items: const [],
      cuotas: [
        for (var i = 0; i < montos.length; i++)
          Cuota(
            numero: i + 1,
            monto: montos[i],
            fechaVencimiento: DateTime(2027, i + 1, 15),
          ),
      ],
    );

    final cuotas = venta.toJson()['cuotas'] as List<Map<String, dynamic>>;
    expect(cuotas, hasLength(3));
    expect(cuotas.first, {
      'numero': 1,
      'monto': '70.33',
      'fecha_vencimiento': '2027-01-15',
    });
    expect(
      sumar(cuotas.map((cuota) => Decimal.parse(cuota['monto'] as String))),
      total,
    );
  });
}
