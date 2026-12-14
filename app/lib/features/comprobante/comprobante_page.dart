import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:share_plus/share_plus.dart';
import 'package:url_launcher/url_launcher.dart';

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

  Future<void> _verComprobante() async {
    final resultado = await ref
        .read(repositorioProvider)
        .descargarPdf(widget.comprobante);
    if (!mounted) return;
    setState(() => this.resultado = resultado);

    final mensaje = switch (resultado.tipo) {
      ResultadoPdfTipo.sinNumero =>
        'La venta todavía no tiene número fiscal. Espera la sincronización.',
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
          '${widget.comprobante.tipoNombre}\n'
          '${widget.comprobante.serieCorrelativo}\n'
          'Total: S/ ${widget.comprobante.total.toStringAsFixed(2)}',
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

  Future<bool> _whatsappInstalado() async {
    final uno = await canLaunchUrl(Uri.parse('whatsapp://send'));
    if (uno) return true;
    return canLaunchUrl(Uri.parse('whatsapp://'));
  }

  Future<void> _enviarPorWhatsApp() async {
    if (compartiendo) return;
    setState(() => compartiendo = true);
    final resultado = await ref
        .read(repositorioProvider)
        .descargarPdf(widget.comprobante);
    if (!mounted) return;

    if (resultado.tipo == ResultadoPdfTipo.sinNumero) {
      setState(() => compartiendo = false);
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'La venta todavía no tiene número fiscal. No hay PDF que compartir.',
          ),
        ),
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

    final whatsappInstalado = await _whatsappInstalado();
    if (!mounted) return;
    if (!whatsappInstalado) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'WhatsApp no está instalado. Se abre el selector general.',
          ),
        ),
      );
    }

    await SharePlus.instance.share(
      ShareParams(
        text: mensajeComprobante(widget.comprobante),
        subject: widget.comprobante.tipoNombre,
        files: [
          XFile.fromData(
            resultado.bytes!,
            name: 'comprobante.pdf',
            mimeType: 'application/pdf',
          ),
        ],
      ),
    );
    if (!mounted) return;
    setState(() => compartiendo = false);
  }

  @override
  Widget build(BuildContext context) {
    final comprobante = widget.comprobante;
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
          OutlinedButton.icon(
            onPressed: _verComprobante,
            icon: const Icon(Icons.picture_as_pdf),
            label: const Text('Ver comprobante'),
          ),
          const SizedBox(height: 8),
          FilledButton.icon(
            onPressed: compartiendo ? null : _enviarPorWhatsApp,
            icon: const Icon(Icons.share),
            label: Text(
              compartiendo ? 'Abriendo selector...' : 'Enviar por WhatsApp',
            ),
          ),
        ],
      ),
    );
  }
}
