import 'package:flutter/material.dart';

import '../../core/repositorio_http.dart' show apiUrl;

class IniciarSesionPage extends StatefulWidget {
  const IniciarSesionPage({
    super.key,
    required this.onIniciarSesion,
    required this.onContinuarSinConexion,
  });
  final Future<void> Function(String usuario, String password) onIniciarSesion;
  final VoidCallback onContinuarSinConexion;

  @override
  State<IniciarSesionPage> createState() => _IniciarSesionPageState();
}

class _IniciarSesionPageState extends State<IniciarSesionPage> {
  final usuario = TextEditingController();
  final password = TextEditingController();
  bool cargando = false;
  String? error;

  @override
  void dispose() {
    usuario.dispose();
    password.dispose();
    super.dispose();
  }

  Future<void> _enviar() async {
    setState(() {
      cargando = true;
      error = null;
    });
    try {
      await widget.onIniciarSesion(usuario.text.trim(), password.text);
    } catch (e) {
      if (mounted) setState(() => error = e.toString());
    } finally {
      if (mounted) setState(() => cargando = false);
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Iniciar sesión')),
    body: Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 420),
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              TextField(
                controller: usuario,
                textInputAction: TextInputAction.next,
                decoration: const InputDecoration(labelText: 'Usuario'),
              ),
              TextField(
                controller: password,
                obscureText: true,
                onSubmitted: (_) => _enviar(),
                decoration: const InputDecoration(labelText: 'Contraseña'),
              ),
              if (error != null) ...[
                const SizedBox(height: 12),
                Text(
                  error!,
                  style: TextStyle(color: Theme.of(context).colorScheme.error),
                ),
              ],
              const SizedBox(height: 20),
              FilledButton(
                onPressed: cargando ? null : _enviar,
                child: Text(cargando ? 'Conectando…' : 'Ingresar'),
              ),
              TextButton(
                onPressed: cargando ? null : widget.onContinuarSinConexion,
                child: const Text('Continuar sin conexión'),
              ),
              const SizedBox(height: 12),
              // Una compilación sin `--dart-define=API_URL` apunta al dominio
              // de ejemplo, que no existe, y entonces la app no reclama: cada
              // intento muere en el DNS y queda como "sin conexión". El
              // 2026-12-15 eso dejó tres ventas trabadas sin una sola pista en
              // pantalla. Mostrar el servidor hace visible ese error de build.
              Text(
                'Servidor: ${Uri.parse(apiUrl).host}',
                style: Theme.of(context).textTheme.bodySmall,
              ),
            ],
          ),
        ),
      ),
    ),
  );
}
