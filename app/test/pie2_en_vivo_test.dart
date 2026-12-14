import 'package:decimal/decimal.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/core/calculos.dart';
import 'package:facturador/main.dart';

void main() {
  setUp(() {
    router.go('/');
  });

  Future<void> abrirModalPorPie2(WidgetTester tester) async {
    await tester.pumpWidget(const ProviderScope(child: FacturadorApp()));
    router.go('/nueva-venta/boleta');
    await tester.pumpAndSettle();
    await tester.tap(find.text('Vidrio incoloro 2 mm'));
    await tester.pumpAndSettle();
  }

  testWidgets('los campos por pie² arrancan vacíos', (tester) async {
    await abrirModalPorPie2(tester);

    final ancho = tester.widget<TextField>(
      find.widgetWithText(TextField, 'Ancho (cm)'),
    );
    final alto = tester.widget<TextField>(
      find.widgetWithText(TextField, 'Alto (cm)'),
    );
    final precio = tester.widget<TextField>(
      find.widgetWithText(TextField, 'Precio unitario con IGV (S/)'),
    );

    expect(ancho.controller!.text, '');
    expect(alto.controller!.text, '');
    expect(precio.controller!.text, '');
    expect(find.text('S/ 211.00'), findsNothing);
  });

  testWidgets('pie² se recalcula con las medidas reales', (tester) async {
    await abrirModalPorPie2(tester);

    await tester.enterText(find.widgetWithText(TextField, 'Ancho (cm)'), '30');
    await tester.enterText(find.widgetWithText(TextField, 'Alto (cm)'), '50');
    await tester.pumpAndSettle();
    expect(find.textContaining('1.6667'), findsOneWidget);

    await tester.enterText(find.widgetWithText(TextField, 'Ancho (cm)'), '13');
    await tester.pumpAndSettle();
    expect(find.textContaining('0.7222'), findsOneWidget);
  });

  testWidgets('precio sugerido coincide con el cálculo compartido', (
    tester,
  ) async {
    await abrirModalPorPie2(tester);

    await tester.enterText(find.widgetWithText(TextField, 'Ancho (cm)'), '30');
    await tester.enterText(find.widgetWithText(TextField, 'Alto (cm)'), '50');
    await tester.pumpAndSettle();

    final sugerido = precioSugeridoPie2(
      anchoCm: Decimal.parse('30'),
      altoCm: Decimal.parse('50'),
      precioPie2: Decimal.parse('18.00'),
      redondeoPaso: Decimal.parse('1.00'),
      clienteFrecuente: false,
    );
    expect(
      find.text('Precio sugerido: S/ ${sugerido.toStringAsFixed(2)}'),
      findsOneWidget,
    );
  });
}
