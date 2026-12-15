import 'dart:typed_data';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:share_plus/share_plus.dart';

import 'modelos.dart';

String mensajeComprobante(ComprobanteVenta comprobante) {
  final serie = comprobante.serieCorrelativo;
  return '${comprobante.tipoNombre} $serie — Total: S/ ${comprobante.total.toStringAsFixed(2)}';
}

/// Nombre con el que viaja el PDF. Antes todos salían como
/// `comprobante.pdf`, así que al cliente le llegaban por WhatsApp varios
/// archivos con el mismo nombre y no sabía cuál era cuál.
String nombreArchivoComprobante(ComprobanteVenta comprobante) =>
    '${comprobante.serieCorrelativo}.pdf';

abstract interface class SelectorCompartir {
  Future<void> compartir({
    required String texto,
    required String asunto,
    required Uint8List pdf,
    String nombreArchivo,
  });
}

class SelectorCompartirSistema implements SelectorCompartir {
  @override
  Future<void> compartir({
    required String texto,
    required String asunto,
    required Uint8List pdf,
    String nombreArchivo = 'comprobante.pdf',
  }) async {
    await SharePlus.instance.share(
      ShareParams(
        text: texto,
        subject: asunto,
        files: [
          XFile.fromData(
            pdf,
            name: nombreArchivo,
            mimeType: 'application/pdf',
          ),
        ],
      ),
    );
  }
}

final selectorCompartirProvider = Provider<SelectorCompartir>(
  (ref) => SelectorCompartirSistema(),
);
