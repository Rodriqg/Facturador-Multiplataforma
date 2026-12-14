import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/main.dart';

void main() {
  testWidgets('cliente inválido muestra errores en la hoja', (tester) async {
    await tester.pumpWidget(const ProviderScope(child: FacturadorApp()));
    router.go('/clientes');
    await tester.pumpAndSettle();

    await tester.tap(find.text('Agregar'));
    await tester.pumpAndSettle();
    await tester.enterText(
      find.widgetWithText(TextField, 'Número de documento'),
      '123',
    );
    await tester.tap(find.text('Guardar'));
    await tester.pumpAndSettle();

    expect(find.text('El DNI debe tener 8 dígitos.'), findsOneWidget);
    expect(find.byType(SnackBar), findsNothing);
    expect(find.text('Nuevo cliente'), findsOneWidget);
  });

  testWidgets('cliente válido guarda y cierra la hoja', (tester) async {
    await tester.pumpWidget(const ProviderScope(child: FacturadorApp()));
    router.go('/clientes');
    await tester.pumpAndSettle();

    await tester.tap(find.text('Agregar'));
    await tester.pumpAndSettle();
    await tester.enterText(
      find.widgetWithText(TextField, 'Número de documento'),
      '12345678',
    );
    await tester.enterText(
      find.widgetWithText(TextField, 'Nombre o razón social'),
      'Juan Perez',
    );
    await tester.tap(find.text('Guardar'));
    await tester.pumpAndSettle();

    expect(find.text('Nuevo cliente'), findsNothing);
    expect(find.byType(SnackBar), findsNothing);
  });

  testWidgets('producto inválido muestra errores en la hoja', (tester) async {
    await tester.pumpWidget(const ProviderScope(child: FacturadorApp()));
    router.go('/productos');
    await tester.pumpAndSettle();

    await tester.tap(find.text('Agregar'));
    await tester.pumpAndSettle();
    await tester.enterText(
      find.widgetWithText(TextField, 'Precio por unidad (S/)'),
      '',
    );
    await tester.tap(find.text('Guardar'));
    await tester.pumpAndSettle();

    expect(find.text('Escribe un precio válido.'), findsOneWidget);
    expect(find.text('Escribe el nombre del producto.'), findsOneWidget);
    expect(find.byType(SnackBar), findsNothing);
    expect(find.text('Nuevo producto'), findsOneWidget);
  });
}
