// ignore_for_file: unnecessary_underscores
import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'features/clientes/clientes_page.dart';
import 'features/inicio/inicio_page.dart';
import 'features/productos/productos_page.dart';
import 'features/ventas/nueva_venta_page.dart';
import 'features/ventas/ventas_page.dart';
import 'features/comprobante/comprobante_page.dart';
import 'features/notas/nota_credito_page.dart';
import 'core/modelos.dart';
import 'core/db/base_datos.dart';
import 'core/repositorio.dart';
import 'core/repositorio_http.dart';
import 'core/tema/tema.dart';
import 'features/auth/iniciar_sesion_page.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final db = await AppDatabase.abrir();
  final repositorio = RepositorioHttp(db: db);
  await repositorio.cargarCacheCatalogos();
  runApp(
    ProviderScope(
      overrides: [
        repositorioProvider.overrideWithValue(repositorio),
        repositorioHttpProvider.overrideWithValue(repositorio),
      ],
      child: AutenticacionApp(repositorio: repositorio),
    ),
  );
}

class AutenticacionApp extends StatefulWidget {
  const AutenticacionApp({super.key, required this.repositorio});
  final RepositorioHttp repositorio;

  @override
  State<AutenticacionApp> createState() => _AutenticacionAppState();
}

class _AutenticacionAppState extends State<AutenticacionApp> {
  late final StreamSubscription<void> _suscripcion;
  Timer? _temporizadorSincronizacion;
  bool? autenticada;

  @override
  void initState() {
    super.initState();
    _suscripcion = widget.repositorio.sesionExpirada.listen((_) {
      if (mounted) setState(() => autenticada = false);
    });
    _restaurarSesion();
    _temporizadorSincronizacion =
        Timer.periodic(const Duration(seconds: 30), (_) {
      if (!mounted) return;
      // El resultado no se espera a propósito: es un reintento de fondo. Pero
      // `intentarSincronizar` puede lanzar `ErrorApi`, y sin capturarlo sería
      // una excepción asíncrona huérfana cada 30 segundos. Se traga: si este
      // intento falla, lo reintenta el siguiente.
      unawaited(
        widget.repositorio.intentarSincronizar().catchError((Object _) {}),
      );
    });
  }

  Future<void> _restaurarSesion() async {
    if (await widget.repositorio.tieneSesion) {
      try {
        await widget.repositorio.sincronizarCatalogos();
        await widget.repositorio.intentarSincronizar();
      } catch (_) {
        // La caché local permite abrir el flujo de venta aunque la API no responda.
      }
    }
    final vigente = await widget.repositorio.tieneSesion;
    if (mounted) setState(() => autenticada = vigente);
  }

  @override
  void dispose() {
    _suscripcion.cancel();
    _temporizadorSincronizacion?.cancel();
    super.dispose();
  }

  Future<void> _iniciarSesion(String usuario, String password) async {
    await widget.repositorio.iniciarSesion(usuario, password);
    if (mounted) setState(() => autenticada = true);
  }

  void _continuarSinConexion() => setState(() => autenticada = true);

  @override
  Widget build(BuildContext context) {
    if (autenticada == null) {
      return const MaterialApp(
        home: Scaffold(body: Center(child: CircularProgressIndicator())),
      );
    }
    if (!autenticada!) {
      return MaterialApp(
        title: 'Facturador Vidriería',
        theme: temaFacturador(),
        home: IniciarSesionPage(
          onIniciarSesion: _iniciarSesion,
          onContinuarSinConexion: _continuarSinConexion,
        ),
      );
    }
    return const FacturadorApp();
  }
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
    GoRoute(path: '/ventas', builder: (_, __) => const VentasPage()),
    GoRoute(
      path: '/nota-credito',
      builder: (_, estado) =>
          NotaCreditoPage(comprobante: estado.extra! as ComprobanteVenta),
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
