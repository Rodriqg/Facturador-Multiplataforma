import 'package:flutter_test/flutter_test.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:facturador/main.dart';

void main() {
  testWidgets('Inicio presenta accesos principales', (tester) async {
    await tester.pumpWidget(const ProviderScope(child: FacturadorApp()));
    expect(find.text('Nueva boleta'), findsOneWidget);
    expect(find.text('Clientes'), findsOneWidget);
    expect(find.text('Productos'), findsOneWidget);
    expect(
      tester
          .getSize(find.widgetWithText(OutlinedButton, 'Nueva boleta'))
          .height,
      greaterThanOrEqualTo(48),
    );
  });
  testWidgets('Pantalla Clientes abre y muestra búsqueda', (tester) async {
    await tester.pumpWidget(const ProviderScope(child: FacturadorApp()));
    await tester.tap(find.text('Clientes'));
    await tester.pumpAndSettle();
    expect(find.text('Buscar por nombre o documento'), findsOneWidget);
    expect(find.text('Agregar'), findsOneWidget);
    expect(find.text('COLEGIO SAN JOSE'), findsOneWidget);
  });
  testWidgets('Pantalla Productos abre con productos de muestra', (
    tester,
  ) async {
    await tester.pumpWidget(const ProviderScope(child: FacturadorApp()));
    router.go('/productos');
    await tester.pumpAndSettle();
    expect(find.text('Buscar producto'), findsOneWidget);
    expect(find.textContaining('Vidrio incoloro 2 mm'), findsOneWidget);
  });
}
