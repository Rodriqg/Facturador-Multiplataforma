import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../core/comprobante.dart';
import '../../core/modelos.dart';
import '../../core/repositorio.dart';

class ComprobantePage extends ConsumerStatefulWidget {
  const ComprobantePage({super.key, required this.comprobante});

  final ComprobanteVenta comprobante;

  @override
  ConsumerState<ComprobantePage> createState() => _ComprobantePageState();
}

class _ComprobantePageState extends ConsumerState<ComprobantePage> {
  ResultadoDescargaPdf? resultado;
  bool compartiendo = false;
  bool cargando = false;
  late ComprobanteVenta comprobante;
  FormatoPdf formato = FormatoPdf.A4;

  @override
  void initState() {
    super.initState();
    comprobante = widget.comprobante;
    _recargar();
  }

  Future<void> _recargar() async {
    if (cargando) return;
    setState(() => cargando = true);
    final repositorio = ref.read(repositorioProvider);
    try {
      await repositorio.intentarSincronizar();
      final actual = await repositorio.obtenerComprobante(comprobante.id);
      if (!mounted) return;
      setState(() {
        if (actual != null) comprobante = actual;
        cargando = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() => cargando = false);
    }
  }

  Future<void> _verComprobante() async {
    final resultado = await ref
        .read(repositorioProvider)
        .descargarPdf(comprobante, formato: formato);
    if (!mounted) return;
    setState(() => this.resultado = resultado);

    final mensaje = switch (resultado.tipo) {
      ResultadoPdfTipo.sinNumeroLocal =>
        'Todavía no se sincronizó. Cuando se sincronice aparecerá la serie y el correlativo.',
      ResultadoPdfTipo.sinNumeroServidor =>
        'El servidor respondió que esta venta todavía no tiene número fiscal.',
      ResultadoPdfTipo.sinNumero =>
        'La venta todavía no tiene número fiscal.',
      ResultadoPdfTipo.sinRed =>
        'Sin red. El comprobante sigue en la cola; reintenta cuando haya señal.',
      ResultadoPdfTipo.pdf => null,
    };
    if (mensaje != null) {
      ScaffoldMessenger.of(
        context,
      ).showSnackBar(SnackBar(content: Text(mensaje)));
      return;
    }
    if (!mounted) return;
    showDialog<void>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Comprobante descargado'),
        content: Text(
          '${comprobante.tipoNombre}\n'
          '${comprobante.serieCorrelativo}\n'
          'Total: S/ ${comprobante.total.toStringAsFixed(2)}\n'
          '${formato.descripcion}',
        ),
        actions: [
          FilledButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Cerrar'),
          ),
        ],
      ),
    );
  }

  Future<void> _enviarPorWhatsApp() async {
    if (compartiendo) return;
    setState(() => compartiendo = true);
    final resultado = await ref
        .read(repositorioProvider)
        .descargarPdf(comprobante, formato: formato);
    if (!mounted) return;

    if (resultado.tipo == ResultadoPdfTipo.sinNumero ||
        resultado.tipo == ResultadoPdfTipo.sinNumeroLocal ||
        resultado.tipo == ResultadoPdfTipo.sinNumeroServidor) {
      setState(() => compartiendo = false);
      final mensaje =
          resultado.tipo == ResultadoPdfTipo.sinNumeroServidor
              ? 'El servidor respondió que esta venta todavía no tiene número fiscal.'
              : 'Todavía no se sincronizó. No hay PDF que compartir.';
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(mensaje)),
      );
      return;
    }
    if (resultado.tipo == ResultadoPdfTipo.sinRed) {
      setState(() => compartiendo = false);
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Sin red. Vuelve a intentarlo cuando haya señal.'),
        ),
      );
      return;
    }

    await ref
        .read(selectorCompartirProvider)
        .compartir(
          texto: mensajeComprobante(comprobante),
          asunto: comprobante.tipoNombre,
          pdf: resultado.bytes!,
          nombreArchivo: nombreArchivoComprobante(comprobante),
        );
    if (!mounted) return;
    setState(() => compartiendo = false);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Comprobante')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    comprobante.tipoNombre,
                    style: Theme.of(context).textTheme.titleLarge,
                  ),
                  const SizedBox(height: 8),
                  Text(comprobante.serieCorrelativo),
                  Text('Total: S/ ${comprobante.total.toStringAsFixed(2)}'),
                  const SizedBox(height: 8),
                  Text(
                    'Estado SUNAT: ${comprobante.estadoNombre}',
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Text('Formato', style: Theme.of(context).textTheme.titleSmall),
          const SizedBox(height: 8),
          // El backend ya dibujaba los tres desde siempre; la app pedía A4 y
          // nada más, así que el ticket térmico existía y no se podía usar.
          SegmentedButton<FormatoPdf>(
            segments: [
              for (final opcion in FormatoPdf.values)
                ButtonSegment(value: opcion, label: Text(opcion.etiqueta)),
            ],
            selected: {formato},
            showSelectedIcon: false,
            onSelectionChanged: (seleccion) =>
                setState(() => formato = seleccion.first),
          ),
          const SizedBox(height: 16),
          OutlinedButton.icon(
            onPressed: _verComprobante,
            icon: const Icon(Icons.picture_as_pdf),
            label: const Text('Ver comprobante'),
          ),
          const SizedBox(height: 8),
          OutlinedButton.icon(
            onPressed: cargando ? null : _recargar,
            icon: cargando
                ? const SizedBox.shrink()
                : const Icon(Icons.sync),
            label: Text(cargando ? 'Sincronizando...' : 'Reintentar'),
          ),
          const SizedBox(height: 8),
          FilledButton.icon(
            onPressed: compartiendo ? null : _enviarPorWhatsApp,
            icon: const Icon(Icons.share),
            label: Text(
              compartiendo ? 'Abriendo selector...' : 'Enviar por WhatsApp',
            ),
          ),
          // Solo sobre una boleta o factura que SUNAT ya aceptó. Sobre una
          // cotización no hay nada que corregir, y una nota no se corrige con
          // otra nota: el backend lo rechaza igual, pero ofrecer un botón que va
          // a fallar es peor que no ofrecerlo.
          if (comprobante.admiteNotaCredito) ...[
            const SizedBox(height: 24),
            const Divider(),
            const SizedBox(height: 8),
            Text(
              '¿Te equivocaste o te devolvieron algo?',
              style: Theme.of(context).textTheme.titleSmall,
            ),
            const SizedBox(height: 4),
            // Esto es lo que más se malentiende, así que lo dice la pantalla y
            // no un manual: la nota NO borra el comprobante.
            Text(
              'Una nota de crédito corrige este comprobante. No lo borra: '
              '${comprobante.serieCorrelativo} sigue emitido y aceptado.',
              style: Theme.of(context).textTheme.bodySmall,
            ),
            const SizedBox(height: 8),
            OutlinedButton.icon(
              onPressed: () =>
                  context.push('/nota-credito', extra: comprobante),
              icon: const Icon(Icons.receipt_long),
              label: const Text('Emitir nota de crédito'),
            ),
          ],
        ],
      ),
    );
  }
}
