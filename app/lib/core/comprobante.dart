import 'dart:typed_data';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:share_plus/share_plus.dart';

import 'modelos.dart';

String mensajeComprobante(ComprobanteVenta comprobante) {
  final serie = comprobante.serieCorrelativo;
  return '${comprobante.tipoNombre} $serie — Total: S/ ${comprobante.total.toStringAsFixed(2)}';
}

abstract interface class SelectorCompartir {
  Future<void> compartir({
    required String texto,
    required String asunto,
    required Uint8List pdf,
  });
}

class SelectorCompartirSistema implements SelectorCompartir {
  @override
  Future<void> compartir({
    required String texto,
    required String asunto,
    required Uint8List pdf,
  }) async {
    await SharePlus.instance.share(
      ShareParams(
        text: texto,
        subject: asunto,
        files: [
          XFile.fromData(
            pdf,
            name: 'comprobante.pdf',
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
