import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../core/modelos.dart';
import '../../core/repositorio.dart';

class VentasPage extends ConsumerStatefulWidget {
  const VentasPage({super.key});

  @override
  ConsumerState<VentasPage> createState() => _VentasPageState();
}

class _VentasPageState extends ConsumerState<VentasPage> {
  List<ComprobanteVenta>? ventas;
  bool cargando = false;

  @override
  void initState() {
    super.initState();
    _cargar();
  }

  Future<void> _cargar() async {
    setState(() => cargando = true);
    final repositorio = ref.read(repositorioProvider);
    try {
      await repositorio.intentarSincronizar();
      final ventas = await repositorio.listarVentas();
      if (!mounted) return;
      setState(() {
        this.ventas = ventas;
        cargando = false;
      });
    } catch (_) {
      final locales = await repositorio.listarVentas();
      if (!mounted) return;
      setState(() {
        ventas = locales;
        cargando = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final ventas = this.ventas;
    return Scaffold(
      appBar: AppBar(title: const Text('Ventas')),
      body: RefreshIndicator(
        onRefresh: _cargar,
        child: ventas == null
            ? const Center(child: CircularProgressIndicator())
            : ventas.isEmpty
                ? const ListTile(title: Text('Todavía no hay ventas'))
                : ListView.separated(
                    physics: const AlwaysScrollableScrollPhysics(),
                    padding: const EdgeInsets.all(16),
                    itemCount: ventas.length,
                    separatorBuilder: (_, _) => const SizedBox(height: 8),
                    itemBuilder: (context, index) {
                      final venta = ventas[index];
                      final fecha = venta.fechaEmision;
                      final fechaTexto = fecha == null
                          ? 'Sin fecha fiscal'
                          : fecha.toIso8601String().split('T').first;
                      return Card(
                        child: ListTile(
                          title: Text(
                            venta.serieCorrelativo,
                            style: Theme.of(context).textTheme.titleMedium,
                          ),
                          subtitle: Text(
                            '${venta.tipoNombre}\n'
                            'S/ ${venta.total.toStringAsFixed(2)} · $fechaTexto\n'
                            '${venta.estadoNombre}',
                          ),
                          isThreeLine: true,
                          trailing: const Icon(Icons.chevron_right),
                          onTap: () => context.push(
                            '/comprobante',
                            extra: venta,
                          ),
                        ),
                      );
                    },
                  ),
      ),
    );
  }
}
