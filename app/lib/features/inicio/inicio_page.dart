import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

class InicioPage extends StatelessWidget {
  const InicioPage({super.key});
  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Vidriería · Facturador')),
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
        ],
      ),
    ),
  );
}
