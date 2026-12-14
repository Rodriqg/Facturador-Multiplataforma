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
  TextColumn get serie => text().nullable()();
  IntColumn get correlativo => integer().nullable()();
  TextColumn get estadoSunat => text().nullable()();
  TextColumn get fechaEmision => text().nullable()();
  TextColumn get total => text().nullable()();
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
  int get schemaVersion => 2;

  @override
  MigrationStrategy get migration => MigrationStrategy(
    onCreate: (migrator) => migrator.createAll(),
    onUpgrade: (migrator, desde, hasta) async {
      if (desde < 2) {
        await migrator.addColumn(ventasLocales, ventasLocales.serie);
        await migrator.addColumn(ventasLocales, ventasLocales.correlativo);
        await migrator.addColumn(ventasLocales, ventasLocales.estadoSunat);
        await migrator.addColumn(ventasLocales, ventasLocales.fechaEmision);
        await migrator.addColumn(ventasLocales, ventasLocales.total);
      }
    },
  );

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

  Future<List<ColaSincronizacionData>> leerPendientes() => (select(
    colaSincronizacion,
  )..where((fila) => fila.estado.equals('PENDIENTE'))).get();

  Future<int> contarPendientes() async => (await leerPendientes()).length;

  Future<void> marcarSincronizada(String ventaId) async {
    await (update(
      colaSincronizacion,
    )..where((fila) => fila.ventaId.equals(ventaId))).write(
      const ColaSincronizacionCompanion(estado: Value('SINCRONIZADA')),
    );
    await (update(ventasLocales)..where((fila) => fila.id.equals(ventaId)))
        .write(const VentasLocalesCompanion(estado: Value('SINCRONIZADA')));
  }

  Future<void> guardarRespuestaServidor({
    required String ventaId,
    required String? serie,
    required int? correlativo,
    required String estado,
    required String? estadoSunat,
    required String? fechaEmision,
    required String? total,
  }) async {
    await (update(
      ventasLocales,
    )..where((fila) => fila.id.equals(ventaId))).write(
      VentasLocalesCompanion(
        estado: Value(estado),
        serie: Value(serie),
        correlativo: Value(correlativo),
        estadoSunat: Value(estadoSunat),
        fechaEmision: Value(fechaEmision),
        total: Value(total),
      ),
    );
  }

  Future<void> marcarRechazada(String ventaId, String motivo) async {
    await (update(
      colaSincronizacion,
    )..where((fila) => fila.ventaId.equals(ventaId))).write(
      ColaSincronizacionCompanion(
        estado: const Value('RECHAZADA'),
        ultimoIntento: Value(motivo),
      ),
    );
    await (update(ventasLocales)..where((fila) => fila.id.equals(ventaId)))
        .write(const VentasLocalesCompanion(estado: Value('RECHAZADA')));
  }

  Future<int> incrementarIntentos(String ventaId) async {
    final fila = await (select(
      colaSincronizacion,
    )..where((item) => item.ventaId.equals(ventaId))).getSingle();
    final intentos = fila.intentos + 1;
    await (update(colaSincronizacion)
          ..where((item) => item.ventaId.equals(ventaId)))
        .write(ColaSincronizacionCompanion(intentos: Value(intentos)));
    return intentos;
  }

  Future<void> marcarEnAtencion(String ventaId) async {
    await (update(colaSincronizacion)
          ..where((fila) => fila.ventaId.equals(ventaId)))
        .write(const ColaSincronizacionCompanion(estado: Value('EN_ATENCION')));
    await (update(ventasLocales)..where((fila) => fila.id.equals(ventaId)))
        .write(const VentasLocalesCompanion(estado: Value('EN_ATENCION')));
  }

  Future<List<VentasLocale>> leerVentas() => (select(
    ventasLocales,
  )..orderBy([(fila) => OrderingTerm.desc(fila.creadoEn)])).get();
}
