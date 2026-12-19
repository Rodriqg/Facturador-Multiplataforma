import 'package:decimal/decimal.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:uuid/uuid.dart';

import '../../core/modelos.dart';
import '../../core/repositorio.dart';
import '../../core/repositorio_http.dart' show ErrorApi;

/// Emitir una nota de crédito sobre un comprobante que SUNAT ya aceptó.
///
/// El modelo mental con el que se pidió esto fue "entro, busco el comprobante,
/// le doy a generar nota de crédito y un motivo". Esta pantalla es eso, con una
/// aclaración que no es un detalle: **la nota no borra el comprobante**. La
/// boleta sigue emitida y aceptada; la nota es un documento aparte que le resta
/// efecto. Por eso el texto no dice "eliminar" en ningún lado.
///
/// Tres motivos anulan el comprobante entero (01, 02 y 06) y con ésos los ítems
/// se copian solos y no se pueden tocar: una anulación parcial no es una
/// anulación. Los otros tres dejan elegir cuánto de cada ítem vuelve.
class NotaCreditoPage extends ConsumerStatefulWidget {
  const NotaCreditoPage({required this.comprobante, super.key});

  final ComprobanteVenta comprobante;

  @override
  ConsumerState<NotaCreditoPage> createState() => _NotaCreditoPageState();
}

class _NotaCreditoPageState extends ConsumerState<NotaCreditoPage> {
  MotivoNotaCredito motivo = MotivoNotaCredito.devolucionTotal;
  final sustentoControlador = TextEditingController();
  List<VentaItemNueva>? itemsOriginales;
  /// Cuánto de cada ítem entra en la nota, por posición en `itemsOriginales`.
  final Map<int, Decimal> cantidades = {};
  String? error;
  bool cargando = true, emitiendo = false;

  @override
  void initState() {
    super.initState();
    _cargarItems();
  }

  @override
  void dispose() {
    sustentoControlador.dispose();
    super.dispose();
  }

  Future<void> _cargarItems() async {
    try {
      final items = await ref
          .read(repositorioProvider)
          .itemsDelComprobante(widget.comprobante.id);
      if (!mounted) return;
      setState(() {
        itemsOriginales = items;
        cargando = false;
        _copiarTodo();
      });
    } catch (fallo) {
      if (!mounted) return;
      setState(() {
        cargando = false;
        error =
            'No se pudieron traer los ítems del comprobante. '
            'Una nota de crédito necesita conexión: revisá la red y volvé a entrar.';
      });
    }
  }

  void _copiarTodo() {
    cantidades.clear();
    final items = itemsOriginales ?? const <VentaItemNueva>[];
    for (var indice = 0; indice < items.length; indice++) {
      cantidades[indice] = items[indice].cantidad;
    }
  }

  Decimal get totalNota {
    Decimal total = Decimal.zero;
    final items = itemsOriginales ?? const <VentaItemNueva>[];
    cantidades.forEach((indice, cantidad) {
      if (indice >= items.length) return;
      final precio = items[indice].precioUnitarioConIgv ?? Decimal.zero;
      total += precio * cantidad;
    });
    return total;
  }

  List<VentaItemNueva> get itemsDeLaNota => [
    for (final entrada in cantidades.entries)
      if (entrada.value > Decimal.zero)
        VentaItemNueva(
          descripcion: itemsOriginales![entrada.key].descripcion,
          productoId: itemsOriginales![entrada.key].productoId,
          unidadSunat: itemsOriginales![entrada.key].unidadSunat,
          anchoCm: itemsOriginales![entrada.key].anchoCm,
          altoCm: itemsOriginales![entrada.key].altoCm,
          cantidad: entrada.value,
          modoPrecio: ModoPrecio.UNITARIO,
          precioUnitarioConIgv:
              itemsOriginales![entrada.key].precioUnitarioConIgv,
        ),
  ];

  bool get puedeEmitir =>
      !emitiendo &&
      sustentoControlador.text.trim().isNotEmpty &&
      itemsDeLaNota.isNotEmpty &&
      totalNota <= widget.comprobante.total;

  Future<void> _emitir() async {
    final total = totalNota;
    final confirmado = await showDialog<bool>(
      context: context,
      builder: (contexto) => AlertDialog(
        title: const Text('¿Emitir la nota de crédito?'),
        content: Text(
          'Se va a emitir una nota de crédito de '
          'S/ ${total.toStringAsFixed(2)} sobre '
          '${widget.comprobante.serieCorrelativo}, por "${motivo.etiqueta.toLowerCase()}".\n\n'
          'Se envía a SUNAT y no se puede deshacer. '
          '${widget.comprobante.serieCorrelativo} sigue existiendo: la nota no lo borra.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(contexto).pop(false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(contexto).pop(true),
            child: const Text('Emitir'),
          ),
        ],
      ),
    );
    if (confirmado != true || !mounted) return;

    setState(() {
      emitiendo = true;
      error = null;
    });
    try {
      final creada = await ref
          .read(repositorioProvider)
          .crearNotaCredito(
            widget.comprobante.id,
            NotaCreditoNueva(
              id: const Uuid().v4(),
              motivo: motivo,
              sustento: sustentoControlador.text.trim(),
              items: itemsDeLaNota,
            ),
          );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('Nota de crédito ${creada.serieCorrelativo} emitida'),
        ),
      );
      context.pushReplacement('/comprobante', extra: creada);
    } catch (fallo) {
      if (!mounted) return;
      setState(() {
        emitiendo = false;
        error = _mensajeDeError(fallo);
      });
    }
  }

  /// El backend ya contesta en español y con el detalle exacto (cuánto queda por
  /// acreditar, por ejemplo), así que su mensaje se muestra tal cual en vez de
  /// taparlo con un "ocurrió un error" que no ayuda a nadie.
  String _mensajeDeError(Object fallo) {
    if (fallo is ErrorApi) {
      if (fallo.mensaje.isNotEmpty) return fallo.mensaje;
      return switch (fallo.estado) {
        422 => 'La nota no cumple una regla del comprobante.',
        409 => 'Esa nota ya estaba registrada.',
        404 => 'No se encontró el comprobante.',
        _ => 'No se pudo emitir la nota.',
      };
    }
    return 'No se pudo emitir la nota. Una nota de crédito necesita conexión.';
  }

  @override
  Widget build(BuildContext context) {
    final items = itemsOriginales ?? const <VentaItemNueva>[];
    final seExcede = totalNota > widget.comprobante.total;
    return Scaffold(
      appBar: AppBar(title: const Text('Nota de crédito')),
      body: cargando
          ? const Center(child: CircularProgressIndicator())
          : ListView(
              padding: const EdgeInsets.all(16),
              children: [
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Corrige ${widget.comprobante.tipoNombre.toLowerCase()} '
                          '${widget.comprobante.serieCorrelativo}',
                          style: Theme.of(context).textTheme.titleMedium,
                        ),
                        const SizedBox(height: 4),
                        Text(
                          'Total del comprobante: '
                          'S/ ${widget.comprobante.total.toStringAsFixed(2)}',
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 16),
                Text('Motivo', style: Theme.of(context).textTheme.titleSmall),
                for (final opcion in MotivoNotaCredito.values)
                  RadioListTile<MotivoNotaCredito>(
                    value: opcion,
                    groupValue: motivo,
                    title: Text(opcion.etiqueta),
                    subtitle: Text(opcion.ayuda),
                    onChanged: emitiendo
                        ? null
                        : (elegido) => setState(() {
                            motivo = elegido!;
                            if (motivo.esPorElTotal) _copiarTodo();
                          }),
                  ),
                const SizedBox(height: 16),
                TextField(
                  controller: sustentoControlador,
                  maxLength: 250,
                  maxLines: 2,
                  enabled: !emitiendo,
                  onChanged: (_) => setState(() {}),
                  decoration: const InputDecoration(
                    labelText: 'Sustento',
                    hintText: 'Por qué se emite. Va impreso en la nota.',
                    border: OutlineInputBorder(),
                  ),
                ),
                const SizedBox(height: 8),
                Text(
                  motivo.esPorElTotal
                      ? 'Este motivo anula el comprobante entero, así que la nota '
                            'lleva todos los ítems.'
                      : 'Elegí cuánto de cada ítem entra en la nota.',
                  style: Theme.of(context).textTheme.bodySmall,
                ),
                const SizedBox(height: 8),
                for (var indice = 0; indice < items.length; indice++)
                  _filaItem(indice, items[indice]),
                const SizedBox(height: 16),
                Card(
                  color: seExcede
                      ? Theme.of(context).colorScheme.errorContainer
                      : null,
                  child: ListTile(
                    title: const Text('Total de la nota'),
                    trailing: Text(
                      'S/ ${totalNota.toStringAsFixed(2)}',
                      style: Theme.of(context).textTheme.titleMedium,
                    ),
                    subtitle: seExcede
                        ? const Text(
                            'Se pasa del total del comprobante. No se puede emitir.',
                          )
                        : null,
                  ),
                ),
                if (error != null) ...[
                  const SizedBox(height: 16),
                  Card(
                    color: Theme.of(context).colorScheme.errorContainer,
                    child: Padding(
                      padding: const EdgeInsets.all(16),
                      child: Text(error!),
                    ),
                  ),
                ],
                const SizedBox(height: 16),
                FilledButton.icon(
                  onPressed: puedeEmitir ? _emitir : null,
                  icon: const Icon(Icons.receipt_long),
                  label: Text(
                    emitiendo ? 'Emitiendo...' : 'Emitir nota de crédito',
                  ),
                ),
              ],
            ),
    );
  }

  Widget _filaItem(int indice, VentaItemNueva item) {
    final elegida = cantidades[indice] ?? Decimal.zero;
    final precio = item.precioUnitarioConIgv ?? Decimal.zero;
    final bloqueado = motivo.esPorElTotal || emitiendo;
    return Card(
      child: ListTile(
        title: Text(item.descripcion),
        subtitle: Text(
          'Vendidas: ${item.cantidad} · S/ ${precio.toStringAsFixed(2)} c/u\n'
          'En la nota: $elegida · S/ ${(precio * elegida).toStringAsFixed(2)}',
        ),
        isThreeLine: true,
        trailing: bloqueado
            ? null
            : Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  IconButton(
                    onPressed: elegida > Decimal.zero
                        ? () => setState(
                            () => cantidades[indice] = elegida - Decimal.one,
                          )
                        : null,
                    icon: const Icon(Icons.remove),
                  ),
                  IconButton(
                    onPressed: elegida < item.cantidad
                        ? () => setState(
                            () => cantidades[indice] = elegida + Decimal.one,
                          )
                        : null,
                    icon: const Icon(Icons.add),
                  ),
                ],
              ),
      ),
    );
  }
}
