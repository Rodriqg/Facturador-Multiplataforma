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
  Future<List<ComprobanteVenta>> listarVentas();
  Future<ComprobanteVenta?> obtenerComprobante(String id);
  /// `formato` elige la representación impresa: la hoja A4 o uno de los dos
  /// anchos de papel térmico. El backend ya dibuja los tres.
  Future<ResultadoDescargaPdf> descargarPdf(
    ComprobanteVenta comprobante, {
    FormatoPdf formato,
  });

  /// Los ítems del comprobante, para poder prellenar una nota de crédito con lo
  /// que de verdad se vendió en vez de hacerle tipear todo de nuevo.
  Future<List<VentaItemNueva>> itemsDelComprobante(String ventaId);

  /// Emite una nota de crédito sobre `ventaId`.
  ///
  /// **Esta operación NO es offline.** Todo lo demás en esta app se encola y se
  /// sincroniza después, pero una nota no: el backend tiene que validar que la
  /// suma de las notas no pase el total del comprobante, y eso depende de las
  /// otras notas que el teléfono no conoce. Dejarla salir offline sería prometer
  /// una numeración que puede no existir. Si no hay conexión, falla y lo dice.
  Future<ComprobanteVenta> crearNotaCredito(
    String ventaId,
    NotaCreditoNueva nota,
  );

  /// Borra la sesión y devuelve a la pantalla de ingreso. Existe porque sin
  /// esto no había cómo volver a entrar: el token dura ocho horas, y al
  /// vencerse la app seguía mostrando el menú como si nada.
  Future<void> cerrarSesion();
}

class RepositorioMemoria implements Repositorio {
  RepositorioMemoria({this.db, this.redActivada = false});
  final AppDatabase? db;
  bool redActivada;
  final DateTime fecha = DateTime.utc(2026, 12, 12);
  final List<VentaNueva> ventasLocales = [];
  final Map<String, ComprobanteVenta> comprobantes = {};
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
  Future<List<ComprobanteVenta>> listarVentas() async {
    if (db != null) {
      final filas = await db!.leerVentas();
      return [
        for (final fila in filas)
          ComprobanteVenta(
            id: fila.id,
            tipo: TipoVenta.values.byName(fila.tipo),
            total: fila.total != null
                ? Decimal.parse(fila.total!)
                : Decimal.zero,
            estado: fila.estadoSunat == 'ACEPTADA'
                ? EstadoComprobante.ACEPTADA
                : fila.estado == 'SINCRONIZADA'
                    ? EstadoComprobante.EN_COLA
                    : EstadoComprobante.SIN_NUMERO,
            serie: fila.serie,
            correlativo: fila.correlativo,
            fechaEmision: fila.fechaEmision == null
                ? null
                : DateTime.tryParse(fila.fechaEmision!),
          ),
      ];
    }
    return [
      for (final venta in ventasLocales)
        comprobantes[venta.id] ??
            ComprobanteVenta(
              id: venta.id,
              tipo: venta.tipo,
              total: _totalVenta(venta),
              estado: EstadoComprobante.SIN_NUMERO,
            ),
    ];
  }

  @override
  Future<ComprobanteVenta?> obtenerComprobante(String id) async =>
      comprobantes[id] ??
      (ventasLocales.any((venta) => venta.id == id)
          ? (await listarVentas()).singleWhere((venta) => venta.id == id)
          : null);

  Decimal _totalVenta(VentaNueva venta) {
    Decimal total = Decimal.zero;
    for (final item in venta.items) {
      total += item.importeConIgv ??
          (item.precioUnitarioConIgv ?? Decimal.zero) * item.cantidad;
    }
    return total;
  }

  @override
  Future<int> contarVentasPendientes() async {
    if (db != null) return db!.contarPendientes();
    return ventasLocales.length;
  }

  /// En memoria la nota se arma igual que en el servidor pero sin red: sirve
  /// para los tests de pantalla y para que la app corra sin backend.
  @override
  Future<List<VentaItemNueva>> itemsDelComprobante(String ventaId) async {
    final venta = ventasLocales.where((v) => v.id == ventaId);
    return venta.isEmpty ? const [] : venta.first.items;
  }

  @override
  Future<ComprobanteVenta> crearNotaCredito(
    String ventaId,
    NotaCreditoNueva nota,
  ) async {
    final original = comprobantes[ventaId];
    if (original == null) {
      throw StateError('No se encontró el comprobante $ventaId');
    }
    Decimal total = Decimal.zero;
    for (final item in nota.items) {
      total += item.importeConIgv ??
          (item.precioUnitarioConIgv ?? Decimal.zero) * item.cantidad;
    }
    final creada = ComprobanteVenta(
      id: nota.id,
      tipo: original.tipo == TipoVenta.FACTURA
          ? TipoVenta.NOTA_CREDITO_FACTURA
          : TipoVenta.NOTA_CREDITO_BOLETA,
      total: total,
      estado: EstadoComprobante.EN_COLA,
      serie: original.tipo == TipoVenta.FACTURA ? 'FN01' : 'BN01',
      correlativo: 1,
      fechaEmision: DateTime.now(),
    );
    comprobantes[nota.id] = creada;
    return creada;
  }

  @override
  Future<void> cerrarSesion() async {}

  @override
  Future<void> intentarSincronizar() async {
    if (!redActivada) return;
    var correlativo = 0;
    if (db != null) {
      final pendientes = await db!.leerPendientes();
      for (final item in pendientes) {
        correlativo++;
        final venta = ventasLocales.cast<VentaNueva?>().firstWhere(
          (venta) => venta?.id == item.ventaId,
          orElse: () => null,
        );
        final tipo = venta?.tipo.name ?? 'BOLETA';
        final comprobante = ComprobanteVenta(
          id: item.ventaId,
          tipo: TipoVenta.values.byName(tipo),
          total: venta == null ? Decimal.zero : _totalVenta(venta),
          estado: EstadoComprobante.EN_COLA,
          serie: tipo == 'FACTURA' ? 'F001' : 'B001',
          correlativo: correlativo,
          fechaEmision: DateTime.utc(2026, 12, 14),
        );
        comprobantes[item.ventaId] = comprobante;
        await db!.guardarRespuestaServidor(
          ventaId: item.ventaId,
          serie: comprobante.serie,
          correlativo: comprobante.correlativo,
          estado: 'SINCRONIZADA',
          estadoSunat: 'NUMERADA',
          fechaEmision: '2026-12-14',
          total: comprobante.total.toStringAsFixed(2),
        );
        await db!.marcarSincronizada(item.ventaId);
      }
    } else {
      for (final venta in ventasLocales) {
        correlativo++;
        comprobantes[venta.id] = ComprobanteVenta(
          id: venta.id,
          tipo: venta.tipo,
          total: _totalVenta(venta),
          estado: EstadoComprobante.EN_COLA,
          serie: venta.tipo == TipoVenta.FACTURA ? 'F001' : 'B001',
          correlativo: correlativo,
          fechaEmision: DateTime.utc(2026, 12, 14),
        );
      }
    }
  }

  @override
  Future<ResultadoDescargaPdf> descargarPdf(
    ComprobanteVenta comprobante, {
    FormatoPdf formato = FormatoPdf.A4,
  }) async {
    if (!redActivada) return const ResultadoDescargaPdf.sinRed();
    if (comprobante.serie == null || comprobante.correlativo == null) {
      return const ResultadoDescargaPdf.sinNumeroLocal();
    }
    return ResultadoDescargaPdf.pdf(
      Uint8List.fromList(
        utf8.encode(
          'Comprobante falso ${comprobante.tipoNombre} '
          '${comprobante.serieCorrelativo} '
          '${formato.name} '
          'Total S/ ${comprobante.total.toStringAsFixed(2)}',
        ),
      ),
    );
  }
}

final repositorioProvider = Provider<Repositorio>(
  (ref) => RepositorioMemoria(),
);
