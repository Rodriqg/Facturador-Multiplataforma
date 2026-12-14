import 'package:decimal/decimal.dart';

Decimal round4(Decimal anchoCm, Decimal altoCm) =>
    (anchoCm * altoCm / Decimal.fromInt(900))
        .toDecimal(scaleOnInfinitePrecision: 10)
        .round(scale: 4);

Decimal precioSugeridoPie2({
  required Decimal anchoCm,
  required Decimal altoCm,
  required Decimal precioPie2,
  required Decimal redondeoPaso,
  required bool clienteFrecuente,
}) {
  final pie2 = round4(anchoCm, altoCm);
  final bruto = pie2 * precioPie2;
  final unidades = (bruto / redondeoPaso).toDecimal(
    scaleOnInfinitePrecision: 10,
  );
  final ajustado = clienteFrecuente
      ? unidades.floor(scale: 0)
      : unidades.ceil(scale: 0);
  return ajustado * redondeoPaso;
}

class TotalesVenta {
  const TotalesVenta({
    required this.opGravada,
    required this.igv,
    required this.total,
  });
  final Decimal opGravada, igv, total;
}

Decimal redondear2(Decimal valor) => valor.round(scale: 2);

TotalesVenta calcularTotales({required Iterable<Decimal> importesConIgv}) {
  final igvPorcentaje = Decimal.parse('0.18');
  var opGravada = Decimal.zero;
  var igv = Decimal.zero;
  var total = Decimal.zero;
  for (final importe in importesConIgv) {
    final valorVenta = redondear2(
      (importe / (Decimal.one + igvPorcentaje)).toDecimal(
        scaleOnInfinitePrecision: 10,
      ),
    );
    final igvItem = redondear2(importe - valorVenta);
    opGravada += valorVenta;
    igv += igvItem;
    total += redondear2(importe);
  }
  return TotalesVenta(
    opGravada: redondear2(opGravada),
    igv: redondear2(igv),
    total: redondear2(total),
  );
}
