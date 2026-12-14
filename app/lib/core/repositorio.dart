import 'package:decimal/decimal.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:uuid/uuid.dart';
import 'dart:convert';
import 'dart:typed_data';
import 'modelos.dart';
import 'db/base_datos.dart';

abstract interface class Repositorio {
  List<Cliente> buscarClientes(String consulta);
  List<Producto> buscarProductos(String consulta);
  Future<void> guardarCliente(Cliente cliente);
  Future<void> guardarProducto(Producto producto);
  /// Devuelve el comprobante que creó el servidor si la venta alcanzó a
  /// sincronizarse, con su serie y correlativo. Null si quedó en la cola.
  Future<ComprobanteVenta?> guardarVentaOffline(VentaNueva venta);
  Future<int> contarVentasPendientes();
  Future<void> intentarSincronizar();
  Future<ResultadoDescargaPdf> descargarPdf(ComprobanteVenta comprobante);
}

class RepositorioMemoria implements Repositorio {
  RepositorioMemoria({this.db, this.redActivada = false});
  final AppDatabase? db;
  bool redActivada;
  final DateTime fecha = DateTime.utc(2026, 12, 12);
  final List<VentaNueva> ventasLocales = [];
  late final clientes = _clientes();
  late final productos = _productos();

  List<Cliente> _clientes() => [
    _cliente(
      'Comercial Los Andes S.A.C.',
      TipoDocumento.RUC,
      '20612345679',
      '987654321',
      frecuente: true,
    ),
    _cliente('María Quispe Rojas', TipoDocumento.DNI, '12345678', '987123456'),
    _cliente(
      'José Luis Paredes',
      TipoDocumento.DNI,
      '45678901',
      '986234567',
      frecuente: true,
    ),
    _cliente('COLEGIO SAN JOSE', TipoDocumento.SIN_DOCUMENTO, null, null),
  ];

  Cliente _cliente(
    String nombre,
    TipoDocumento tipo,
    String? documento,
    String? telefono, {
    bool frecuente = false,
  }) => Cliente(
    id: const Uuid().v4(),
    tipoDocumento: tipo,
    numeroDocumento: documento,
    nombre: nombre,
    telefono: telefono,
    frecuente: frecuente,
    creadoEn: fecha,
    actualizadoEn: fecha,
  );
  List<Producto> _productos() {
    const nombres = [
      'Vidrio incoloro 2 mm',
      'Vidrio incoloro 3 mm',
      'Vidrio incoloro 4 mm',
      'Vidrio incoloro 5.5 mm',
      'Vidrio incoloro 6 mm',
      'Espejo 2 mm',
      'Espejo 3 mm',
      'Silicona transparente',
      'Ventana fierro con vidrio',
      'Vidrio bronce 4 mm',
    ];
    return List.generate(
      10,
      (i) => Producto(
        id: const Uuid().v4(),
        codigo: 'V${(i + 1).toString().padLeft(3, '0')}',
        nombre: nombres[i],
        tipoPrecio: i < 7 ? TipoPrecio.POR_PIE2 : TipoPrecio.POR_UNIDAD,
        precioConIgv: Decimal.parse(
          [
            '18.00',
            '21.00',
            '27.00',
            '38.00',
            '42.00',
            '48.00',
            '55.00',
            '12.00',
            '250.00',
            '30.00',
          ][i],
        ),
        creadoEn: fecha,
        actualizadoEn: fecha,
      ),
    );
  }

  @override
  List<Cliente> buscarClientes(String q) => clientes
      .where(
        (c) =>
            c.activo &&
            '${c.nombre} ${c.numeroDocumento ?? ''}'.toLowerCase().contains(
              q.toLowerCase(),
            ),
      )
      .toList();
  @override
  List<Producto> buscarProductos(String q) => productos
      .where(
        (p) =>
            p.activo &&
            '${p.nombre} ${p.codigo ?? ''}'.toLowerCase().contains(
              q.toLowerCase(),
            ),
      )
      .toList();
  @override
  Future<void> guardarCliente(Cliente c) async {
    final i = clientes.indexWhere((x) => x.id == c.id);
    if (i < 0) {
      clientes.add(c);
    } else {
      clientes[i] = c;
    }
  }

  @override
  Future<void> guardarProducto(Producto p) async {
    final i = productos.indexWhere((x) => x.id == p.id);
    if (i < 0) {
      productos.add(p);
    } else {
      productos[i] = p;
    }
  }

  @override
  Future<ComprobanteVenta?> guardarVentaOffline(VentaNueva venta) async {
    ventasLocales.removeWhere((item) => item.id == venta.id);
    ventasLocales.add(venta);
    final payload = jsonEncode(venta.toJson());
    if (db != null) {
      await db!.guardarVenta(
        id: venta.id,
        tipo: venta.tipo.name,
        payload: payload,
      );
      await db!.encolar(
        id: const Uuid().v4(),
        ventaId: venta.id,
        payload: payload,
      );
    }
    // El repo de memoria no numera: la venta queda en la cola, sin número.
    return null;
  }

  @override
  Future<int> contarVentasPendientes() async {
    if (db != null) return db!.contarPendientes();
    return ventasLocales.length;
  }

  @override
  Future<void> intentarSincronizar() async {
    if (!redActivada) return;
    if (db != null) {
      final pendientes = await db!.leerPendientes();
      for (final item in pendientes) {
        await db!.marcarSincronizada(item.ventaId);
      }
    }
  }

  @override
  Future<ResultadoDescargaPdf> descargarPdf(
    ComprobanteVenta comprobante,
  ) async {
    if (!redActivada) return const ResultadoDescargaPdf.sinRed();
    if (comprobante.serie == null || comprobante.correlativo == null) {
      return const ResultadoDescargaPdf.sinNumero();
    }
    return ResultadoDescargaPdf.pdf(
      Uint8List.fromList(
        utf8.encode(
          'Comprobante falso ${comprobante.tipoNombre} '
          '${comprobante.serieCorrelativo} '
          'Total S/ ${comprobante.total.toStringAsFixed(2)}',
        ),
      ),
    );
  }
}

final repositorioProvider = Provider<Repositorio>(
  (ref) => RepositorioMemoria(),
);
