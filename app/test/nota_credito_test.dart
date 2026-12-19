import 'package:decimal/decimal.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/core/modelos.dart';
import 'package:facturador/features/comprobante/comprobante_page.dart';
import 'package:facturador/features/notas/nota_credito_page.dart';

/// La nota de crédito en la app.
///
/// Lo que más importa acá no es que la pantalla dibuje: es que **no ofrezca el
/// botón donde la nota no corresponde**, y que la pantalla diga que la nota no
/// borra el comprobante. Ese malentendido es el que motivó todo el entregable.
void main() {
  ComprobanteVenta comprobante({
    required TipoVenta tipo,
    EstadoComprobante estado = EstadoComprobante.ACEPTADA,
    String total = '1760.00',
  }) => ComprobanteVenta(
    id: 'id-1',
    tipo: tipo,
    total: Decimal.parse(total),
    estado: estado,
    serie: tipo == TipoVenta.FACTURA ? 'F001' : 'B001',
    correlativo: 6,
    fechaEmision: DateTime(2026, 12, 19),
  );

  Future<void> montar(WidgetTester tester, Widget pantalla) async {
    await tester.pumpWidget(
      ProviderScope(child: MaterialApp(home: pantalla)),
    );
    await tester.pumpAndSettle();
  }

  /// Un `ListView` no construye lo que no entra en pantalla, así que lo que vive
  /// abajo de todo no existe para el buscador hasta que se baja hasta ahí.
  Future<void> bajarHasta(WidgetTester tester, Finder objetivo) async {
    await tester.scrollUntilVisible(
      objetivo,
      300,
      scrollable: find.byType(Scrollable).first,
    );
    await tester.pumpAndSettle();
  }

  group('cuándo se ofrece emitir una nota', () {
    test('una boleta y una factura aceptadas la admiten', () {
      expect(comprobante(tipo: TipoVenta.BOLETA).admiteNotaCredito, isTrue);
      expect(comprobante(tipo: TipoVenta.FACTURA).admiteNotaCredito, isTrue);
    });

    test('una cotización no, porque no es un comprobante fiscal', () {
      expect(comprobante(tipo: TipoVenta.COTIZACION).admiteNotaCredito, isFalse);
    });

    test('una nota de crédito no: no se corrige una nota con otra nota', () {
      expect(
        comprobante(tipo: TipoVenta.NOTA_CREDITO_FACTURA).admiteNotaCredito,
        isFalse,
      );
      expect(
        comprobante(tipo: TipoVenta.NOTA_CREDITO_BOLETA).admiteNotaCredito,
        isFalse,
      );
    });

    test('una que SUNAT todavía no aceptó, tampoco', () {
      for (final estado in [
        EstadoComprobante.EN_COLA,
        EstadoComprobante.SIN_NUMERO,
        EstadoComprobante.RECHAZADA,
        EstadoComprobante.ENVIADA,
      ]) {
        expect(
          comprobante(tipo: TipoVenta.FACTURA, estado: estado)
              .admiteNotaCredito,
          isFalse,
          reason: 'estado $estado',
        );
      }
    });
  });

  testWidgets('el detalle ofrece la nota y aclara que NO borra nada', (
    tester,
  ) async {
    await montar(
      tester,
      ComprobantePage(comprobante: comprobante(tipo: TipoVenta.FACTURA)),
    );
    await bajarHasta(tester, find.text('Emitir nota de crédito'));
    expect(find.text('Emitir nota de crédito'), findsOneWidget);
    expect(find.textContaining('No lo borra'), findsOneWidget);
    expect(find.textContaining('sigue emitido y aceptado'), findsOneWidget);
  });

  testWidgets('sobre una cotización el detalle no ofrece la nota', (
    tester,
  ) async {
    await montar(
      tester,
      ComprobantePage(comprobante: comprobante(tipo: TipoVenta.COTIZACION)),
    );
    expect(find.text('Emitir nota de crédito'), findsNothing);
  });

  testWidgets('sobre una nota de crédito el detalle no ofrece otra nota', (
    tester,
  ) async {
    await montar(
      tester,
      ComprobantePage(
        comprobante: comprobante(tipo: TipoVenta.NOTA_CREDITO_FACTURA),
      ),
    );
    expect(find.text('Emitir nota de crédito'), findsNothing);
  });

  testWidgets('la pantalla de la nota lista los seis motivos del catálogo 09', (
    tester,
  ) async {
    await montar(
      tester,
      NotaCreditoPage(comprobante: comprobante(tipo: TipoVenta.FACTURA)),
    );
    // El encabezado se afirma PRIMERO: después de bajar por los seis motivos
    // queda arriba, fuera de pantalla, y el ListView lo descarta.
    expect(find.textContaining('Corrige factura F001-00000006'), findsOneWidget);
    expect(find.textContaining('S/ 1760.00'), findsWidgets);
    for (final motivo in MotivoNotaCredito.values) {
      await bajarHasta(tester, find.text(motivo.etiqueta));
      expect(find.text(motivo.etiqueta), findsOneWidget, reason: motivo.name);
    }
  });

  testWidgets('sin sustento no se puede emitir: el sustento va impreso', (
    tester,
  ) async {
    await montar(
      tester,
      NotaCreditoPage(comprobante: comprobante(tipo: TipoVenta.FACTURA)),
    );
    final objetivo = find.widgetWithText(FilledButton, 'Emitir nota de crédito');
    await bajarHasta(tester, objetivo);
    final boton = tester.widget<FilledButton>(objetivo);
    expect(
      boton.onPressed,
      isNull,
      reason: 'el sustento está vacío, el botón tiene que estar apagado',
    );
  });

  group('los motivos que anulan el comprobante entero', () {
    test('son el 01, el 02 y el 06, y solo esos', () {
      final porElTotal = MotivoNotaCredito.values
          .where((m) => m.esPorElTotal)
          .map((m) => m.codigo)
          .toList();
      expect(porElTotal, equals(['01', '02', '06']));
    });

    test('los códigos son los del catálogo 09 y no otros', () {
      expect(
        MotivoNotaCredito.values.map((m) => m.codigo).toList(),
        equals(['01', '02', '03', '06', '07', '09']),
      );
    });
  });

  test('lo que la nota manda al backend va en snake_case', () {
    final json = NotaCreditoNueva(
      id: 'nota-1',
      motivo: MotivoNotaCredito.devolucionItem,
      sustento: 'Devolución de dos espejos',
      items: [
        VentaItemNueva(
          descripcion: 'Espejo biselado',
          cantidad: Decimal.parse('2'),
          modoPrecio: ModoPrecio.UNITARIO,
          precioUnitarioConIgv: Decimal.parse('190.00'),
        ),
      ],
    ).toJson();
    expect(json['motivo_codigo'], '07');
    expect(json['motivo_descripcion'], 'Devolución de dos espejos');
    expect((json['items'] as List).length, 1);
    // El contrato no tiene cliente ni tipo acá: los hereda el backend.
    expect(json.containsKey('cliente_id'), isFalse);
    expect(json.containsKey('tipo'), isFalse);
  });
}
