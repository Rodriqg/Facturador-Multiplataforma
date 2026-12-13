import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/core/modelos.dart';
import 'package:decimal/decimal.dart';

void main() {
  test('cliente convierte JSON snake_case', () {
    final c = Cliente.fromJson({
      'id': 'x',
      'tipo_documento': 'SIN_DOCUMENTO',
      'numero_documento': null,
      'nombre': 'Colegio',
      'frecuente': false,
      'activo': true,
      'creado_en': '2026-01-01T00:00:00Z',
      'actualizado_en': '2026-01-02T00:00:00Z',
    });
    expect(c.numeroDocumento, isNull);
    expect(c.toJson()['tipo_documento'], 'SIN_DOCUMENTO');
  });
  test('producto mantiene dinero decimal como texto', () {
    final p = Producto.fromJson({
      'id': 'p',
      'nombre': 'Espejo',
      'tipo_precio': 'POR_PIE2',
      'precio_con_igv': '30.00',
      'unidad_sunat': 'UNIDAD',
      'activo': true,
      'creado_en': '2026-01-01T00:00:00Z',
      'actualizado_en': '2026-01-01T00:00:00Z',
    });
    expect(p.precioConIgv, Decimal.parse('30.00'));
    expect(p.toJson()['precio_con_igv'], '30.00');
    expect(p.tipoPrecio, TipoPrecio.POR_PIE2);
  });
}
