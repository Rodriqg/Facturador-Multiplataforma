// ignore_for_file: unnecessary_underscores
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'features/clientes/clientes_page.dart';
import 'features/inicio/inicio_page.dart';
import 'features/productos/productos_page.dart';
import 'features/ventas/nueva_venta_page.dart';
import 'features/comprobante/comprobante_page.dart';
import 'core/modelos.dart';
import 'core/db/base_datos.dart';
import 'core/repositorio.dart';
import 'core/tema/tema.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final db = await AppDatabase.abrir();
  runApp(
    ProviderScope(
      overrides: [
        repositorioProvider.overrideWithValue(RepositorioMemoria(db: db)),
      ],
      child: const FacturadorApp(),
    ),
  );
}

final router = GoRouter(
  routes: [
    GoRoute(path: '/', builder: (_, __) => const InicioPage()),
    GoRoute(path: '/clientes', builder: (_, __) => const ClientesPage()),
    GoRoute(path: '/productos', builder: (_, __) => const ProductosPage()),
    GoRoute(
      path: '/nueva-venta/:tipo',
      builder: (_, estado) =>
          NuevaVentaPage(tipo: estado.pathParameters['tipo']!),
    ),
    GoRoute(
      path: '/comprobante',
      builder: (_, estado) =>
          ComprobantePage(comprobante: estado.extra! as ComprobanteVenta),
    ),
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
