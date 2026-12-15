import 'package:decimal/decimal.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'dart:typed_data';

import 'package:facturador/core/comprobante.dart';
import 'package:facturador/core/modelos.dart';
import 'package:facturador/core/repositorio.dart';
import 'package:facturador/features/comprobante/comprobante_page.dart';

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

class SelectorFalso implements SelectorCompartir {
  int llamadas = 0;
  String? texto;
  Uint8List? pdf;
  String? nombreArchivo;

  @override
  Future<void> compartir({
    required String texto,
    required String asunto,
    required Uint8List pdf,
    String nombreArchivo = 'comprobante.pdf',
  }) async {
    llamadas++;
    this.texto = texto;
    this.pdf = pdf;
    this.nombreArchivo = nombreArchivo;
  }
}

void main() {
  test('venta sin número devuelve el resultado bloqueante 409', () async {
    final repo = RepositorioMemoria(redActivada: true);

    final resultado = await repo.descargarPdf(comprobante());

    expect(resultado.tipo, ResultadoPdfTipo.sinNumeroLocal);
  });

  test('sin red devuelve resultado sin PDF', () async {
    final repo = RepositorioMemoria(redActivada: false);

    final resultado = await repo.descargarPdf(
      comprobante(serie: 'B001', correlativo: 42),
    );

    expect(resultado.tipo, ResultadoPdfTipo.sinRed);
  });

  testWidgets('tocar Enviar entrega el PDF y el mensaje al selector', (
    tester,
  ) async {
    final selector = SelectorFalso();
    final venta = comprobante(
      serie: 'B001',
      correlativo: 42,
      total: Decimal.parse('123.00'),
    );

    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          selectorCompartirProvider.overrideWithValue(selector),
          repositorioProvider.overrideWithValue(
            RepositorioMemoria(redActivada: true),
          ),
        ],
        child: MaterialApp(home: ComprobantePage(comprobante: venta)),
      ),
    );

    await tester.tap(find.text('Enviar por WhatsApp'));
    await tester.pumpAndSettle();

    expect(selector.llamadas, 1);
    expect(selector.texto, contains('B001-00000042'));
    expect(selector.texto, contains('S/ 123.00'));
    expect(selector.pdf, isNotNull);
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
