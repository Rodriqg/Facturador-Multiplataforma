import 'dart:io';

import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

part 'base_datos.g.dart';

class VentasLocales extends Table {
  TextColumn get id => text()();
  TextColumn get tipo => text()();
  TextColumn get payload => text()();
  TextColumn get estado => text().withDefault(const Constant('PENDIENTE'))();
  TextColumn get creadoEn => text()();
  @override
  Set<Column<Object>> get primaryKey => {id};
}

class ColaSincronizacion extends Table {
  TextColumn get id => text()();
  TextColumn get ventaId => text()();
  TextColumn get payload => text()();
  IntColumn get intentos => integer().withDefault(const Constant(0))();
  TextColumn get ultimoIntento => text().nullable()();
  TextColumn get estado => text().withDefault(const Constant('PENDIENTE'))();
  @override
  Set<Column<Object>> get primaryKey => {id};
}

@DriftDatabase(tables: [VentasLocales, ColaSincronizacion])
class AppDatabase extends _$AppDatabase {
  AppDatabase(super.e);

  static Future<AppDatabase> abrir() async {
    final directorio = await getApplicationDocumentsDirectory();
    final archivo = File(p.join(directorio.path, 'facturador_offline.sqlite'));
    return AppDatabase(NativeDatabase.createInBackground(archivo));
  }

  @override
  int get schemaVersion => 1;

  Future<void> guardarVenta({
    required String id,
    required String tipo,
    required String payload,
  }) async {
    await into(ventasLocales).insertOnConflictUpdate(
      VentasLocalesCompanion.insert(
        id: id,
        tipo: tipo,
        payload: payload,
        estado: const Value('PENDIENTE'),
        creadoEn: DateTime.now().toUtc().toIso8601String(),
      ),
    );
  }

  Future<void> encolar({
    required String id,
    required String ventaId,
    required String payload,
  }) async {
    await into(colaSincronizacion).insertOnConflictUpdate(
      ColaSincronizacionCompanion.insert(
        id: id,
        ventaId: ventaId,
        payload: payload,
        estado: const Value('PENDIENTE'),
      ),
    );
  }

  Future<List<ColaSincronizacionData>> leerPendientes() =>
      (select(colaSincronizacion)
            ..where((fila) => fila.estado.equals('PENDIENTE')))
          .get();

  Future<int> contarPendientes() async =>
      (await leerPendientes()).length;

  Future<void> marcarSincronizada(String ventaId) async {
    await (update(colaSincronizacion)
          ..where((fila) => fila.ventaId.equals(ventaId)))
        .write(const ColaSincronizacionCompanion(estado: Value('SINCRONIZADA')));
    await (update(ventasLocales)..where((fila) => fila.id.equals(ventaId)))
        .write(const VentasLocalesCompanion(estado: Value('SINCRONIZADA')));
  }

  Future<List<VentasLocale>> leerVentas() =>
      (select(ventasLocales)
            ..orderBy([(fila) => OrderingTerm.desc(fila.creadoEn)]))
          .get();
}
