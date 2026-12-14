import 'package:decimal/decimal.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:facturador/core/comprobante.dart';
import 'package:facturador/core/modelos.dart';
import 'package:facturador/core/repositorio.dart';

ComprobanteVenta comprobante({
  String? serie,
  int? correlativo,
  Decimal? total,
}) => ComprobanteVenta(
  id: 'venta-1',
  tipo: TipoVenta.BOLETA,
  serie: serie,
  correlativo: correlativo,
  total: total ?? Decimal.parse('123.00'),
  estado: EstadoComprobante.EN_COLA,
);

void main() {
  test('venta sin número devuelve el resultado bloqueante 409', () async {
    final repo = RepositorioMemoria(redActivada: true);

    final resultado = await repo.descargarPdf(comprobante());

    expect(resultado.tipo, ResultadoPdfTipo.sinNumero);
  });

  test('sin red devuelve resultado sin PDF', () async {
    final repo = RepositorioMemoria(redActivada: false);

    final resultado = await repo.descargarPdf(
      comprobante(serie: 'B001', correlativo: 42),
    );

    expect(resultado.tipo, ResultadoPdfTipo.sinRed);
  });

  test('sin WhatsApp usa el selector general', () {
    expect(destinoCompartir(false), DestinoCompartir.selectorGeneral);
  });

  test('el mensaje lleva serie-correlativo y total reales', () {
    final mensaje = mensajeComprobante(
      comprobante(
        serie: 'B001',
        correlativo: 42,
        total: Decimal.parse('123.00'),
      ),
    );

    expect(mensaje, contains('B001-00000042'));
    expect(mensaje, contains('S/ 123.00'));
    expect(mensaje, isNot('Boleta de venta'));
  });
}
