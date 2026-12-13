// ignore_for_file: unnecessary_underscores
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'features/clientes/clientes_page.dart';
import 'features/inicio/inicio_page.dart';
import 'features/productos/productos_page.dart';
import 'core/tema/tema.dart';

void main() => runApp(const ProviderScope(child: FacturadorApp()));

final router = GoRouter(
  routes: [
    GoRoute(path: '/', builder: (_, __) => const InicioPage()),
    GoRoute(path: '/clientes', builder: (_, __) => const ClientesPage()),
    GoRoute(path: '/productos', builder: (_, __) => const ProductosPage()),
  ],
);

class FacturadorApp extends StatelessWidget {
  const FacturadorApp({super.key});
  @override
  Widget build(BuildContext context) => MaterialApp.router(
    title: 'Facturador Vidriería',
    debugShowCheckedModeBanner: false,
    theme: temaFacturador(),
    routerConfig: router,
  );
}
