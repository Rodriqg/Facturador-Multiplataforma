import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/main.dart';

void main() {
  setUp(() => router.go('/'));

  Future<void> abrir(WidgetTester tester) async {
    await tester.pumpWidget(const ProviderScope(child: FacturadorApp()));
    router.go('/nueva-venta/boleta');
    await tester.pumpAndSettle();
    await tester.tap(find.text('Vidrio incoloro 2 mm'));
    await tester.pumpAndSettle();
  }

  testWidgets('usar el sugerido y cerrar la hoja no revienta el árbol', (tester) async {
    await abrir(tester);
    await tester.enterText(find.widgetWithText(TextField, 'Ancho (cm)'), '30');
    await tester.enterText(find.widgetWithText(TextField, 'Alto (cm)'), '50');
    await tester.pumpAndSettle();
    await tester.tap(find.text('Usar sugerido'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Agregar ítem'));
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
  });

  testWidgets('usar el sugerido dos veces con medidas distintas', (tester) async {
    await abrir(tester);
    await tester.enterText(find.widgetWithText(TextField, 'Ancho (cm)'), '30');
    await tester.enterText(find.widgetWithText(TextField, 'Alto (cm)'), '50');
    await tester.pumpAndSettle();
    await tester.tap(find.text('Usar sugerido'));
    await tester.pumpAndSettle();
    // cambiar medidas despues de haber usado el sugerido
    await tester.enterText(find.widgetWithText(TextField, 'Ancho (cm)'), '13');
    await tester.pumpAndSettle();
    await tester.tap(find.text('Usar sugerido'));
    await tester.pumpAndSettle();
    expect(tester.takeException(), isNull);
  });
}
