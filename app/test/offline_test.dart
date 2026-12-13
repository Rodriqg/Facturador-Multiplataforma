import 'package:drift/native.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:decimal/decimal.dart';
import 'package:uuid/uuid.dart';
import 'package:facturador/core/db/base_datos.dart';
import 'package:facturador/core/modelos.dart';
import 'package:facturador/core/repositorio.dart';

void main() {
  test('sin red guarda la venta y la deja en cola Drift', () async {
    final db = AppDatabase(NativeDatabase.memory());
    addTearDown(db.close);
    final repo = RepositorioMemoria(db: db, redActivada: false);
    final venta = VentaNueva(
      id: const Uuid().v4(),
      tipo: TipoVenta.BOLETA,
      clienteId: const Uuid().v4(),
      formaPago: FormaPago.CONTADO,
      creadoOfflineEn: DateTime.now().toUtc(),
      items: [
        VentaItemNueva(
          descripcion: 'Espejo',
          cantidad: Decimal.one,
          modoPrecio: ModoPrecio.UNITARIO,
          precioUnitarioConIgv: Decimal.parse('30.00'),
          importeConIgv: Decimal.parse('30.00'),
        ),
      ],
    );

    await repo.guardarVentaOffline(venta);

    expect(await repo.contarVentasPendientes(), 1);
    expect((await db.leerVentas()).length, 1);
    expect((await db.leerPendientes()).single.ventaId, venta.id);
  });
}
