import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../core/repositorio.dart';

class InicioPage extends ConsumerWidget {
  const InicioPage({super.key});
  @override
  Widget build(BuildContext context, WidgetRef ref) => Scaffold(
    appBar: AppBar(
      title: const Text('Vidriería · Facturador'),
      actions: [
        IconButton(
          onPressed: () => ref.read(repositorioProvider).cerrarSesion(),
          icon: const Icon(Icons.logout),
          tooltip: 'Cerrar sesión',
        ),
      ],
    ),
    body: Padding(
      padding: const EdgeInsets.all(24),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          const SizedBox(height: 20),
          const Text(
            '¿Qué necesitas hacer?',
            style: TextStyle(fontSize: 26, fontWeight: FontWeight.bold),
          ),
          const SizedBox(height: 20),
          for (final label in ['Nueva boleta', 'Nueva factura', 'Cotización'])
            Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: OutlinedButton(
                onPressed: () {
                  final tipo = label == 'Nueva boleta'
                      ? 'boleta'
                      : label == 'Nueva factura'
                          ? 'factura'
                          : 'cotizacion';
                  context.push('/nueva-venta/$tipo');
                },
                child: Text(label),
              ),
            ),
          const SizedBox(height: 18),
          FilledButton.icon(
            onPressed: () => context.push('/clientes'),
            icon: const Icon(Icons.people),
            label: const Text('Clientes'),
          ),
          const SizedBox(height: 12),
          FilledButton.icon(
            onPressed: () => context.push('/productos'),
            icon: const Icon(Icons.window),
            label: const Text('Productos'),
          ),
          const SizedBox(height: 12),
          FilledButton.icon(
            onPressed: () => context.push('/ventas'),
            icon: const Icon(Icons.receipt_long),
            label: FutureBuilder<int>(
              future: ref.read(repositorioProvider).contarVentasPendientes(),
              builder: (context, snapshot) {
                final pendientes = snapshot.data ?? 0;
                return Text(
                  pendientes == 0
                      ? 'Ventas'
                      : 'Ventas · $pendientes en cola',
                );
              },
            ),
          ),
        ],
      ),
    ),
  );
}
