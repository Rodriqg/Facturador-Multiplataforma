import 'modelos.dart';

enum DestinoCompartir { whatsapp, selectorGeneral }

DestinoCompartir destinoCompartir(bool whatsappInstalado) => whatsappInstalado
    ? DestinoCompartir.whatsapp
    : DestinoCompartir.selectorGeneral;

String mensajeComprobante(ComprobanteVenta comprobante) {
  final serie = comprobante.serieCorrelativo;
  return '${comprobante.tipoNombre} $serie — Total: S/ ${comprobante.total.toStringAsFixed(2)}';
}
