import 'dart:async';
import 'dart:convert';
import 'dart:io';
import 'dart:typed_data';

import 'package:decimal/decimal.dart';
import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:path_provider/path_provider.dart';
import 'package:uuid/uuid.dart';

import 'db/base_datos.dart';
import 'modelos.dart';
import 'repositorio.dart';

const apiUrl = String.fromEnvironment(
  'API_URL',
  defaultValue: 'https://api.facturador-vidrieria.example/api/v1',
);

abstract interface class AlmacenToken {
  Future<String?> leer();
  Future<void> guardar(String token);
  Future<void> borrar();
}

class AlmacenTokenSeguro implements AlmacenToken {
  AlmacenTokenSeguro([FlutterSecureStorage? almacenamiento])
    : _almacenamiento = almacenamiento ?? const FlutterSecureStorage();

  final FlutterSecureStorage _almacenamiento;
  static const _clave = 'jwt_facturador';

  @override
  Future<String?> leer() => _almacenamiento.read(key: _clave);

  @override
  Future<void> guardar(String token) =>
      _almacenamiento.write(key: _clave, value: token);

  @override
  Future<void> borrar() => _almacenamiento.delete(key: _clave);
}

class ErrorApi implements Exception {
  const ErrorApi(this.mensaje, {this.estado});
  final String mensaje;
  final int? estado;
  @override
  String toString() => mensaje;
}

class RepositorioHttp implements Repositorio {
  RepositorioHttp({
    required this.db,
    Dio? dio,
    AlmacenToken? almacenToken,
    String baseUrl = apiUrl,
  }) : _almacenToken = almacenToken ?? AlmacenTokenSeguro(),
       _dio = dio ?? Dio(BaseOptions(baseUrl: _normalizarBaseUrl(baseUrl))) {
    _dio.options.baseUrl = _normalizarBaseUrl(_dio.options.baseUrl);
    _dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) async {
          final token = await _almacenToken.leer();
          if (token != null && token.isNotEmpty) {
            options.headers['Authorization'] = 'Bearer $token';
          }
          handler.next(options);
        },
        onError: (error, handler) async {
          if (error.response?.statusCode == 401) {
            await _almacenToken.borrar();
            _sesionExpirada.add(null);
          }
          handler.next(error);
        },
      ),
    );
  }

  final AppDatabase db;
  final Dio _dio;
  final AlmacenToken _almacenToken;
  final _sesionExpirada = StreamController<void>.broadcast();
  final List<Cliente> _clientes = [];
  final List<Producto> _productos = [];

  Stream<void> get sesionExpirada => _sesionExpirada.stream;
  Future<bool> get tieneSesion async => (await _almacenToken.leer()) != null;
  Future<void> dispose() => _sesionExpirada.close();

  Future<void> iniciarSesion(String usuario, String password) async {
    try {
      final respuesta = await _dio.post<Map<String, dynamic>>(
        'auth/login',
        data: {'usuario': usuario, 'password': password},
      );
      final token = respuesta.data?['token'];
      if (token is! String || token.isEmpty) {
        throw const ErrorApi('El servidor no devolvió un token válido.');
      }
      await _almacenToken.guardar(token);
      await sincronizarCatalogos();
      await intentarSincronizar();
    } on DioException catch (error) {
      throw _errorApi(error);
    }
  }

  @override
  Future<void> cerrarSesion() async {
    await _almacenToken.borrar();
    // Mismo aviso que usa el 401: quien escucha vuelve a la pantalla de
    // ingreso. Sin esto el token se borraba pero la app seguía mostrando el
    // menú, que es justo el estado del que no se podía salir.
    _sesionExpirada.add(null);
  }

  Future<void> cargarCacheCatalogos() async {
    try {
      final directorio = await getApplicationDocumentsDirectory();
      final archivo = File('${directorio.path}/catalogo_cache.json');
      if (!await archivo.exists()) return;
      final cache = (jsonDecode(await archivo.readAsString()) as Map)
          .cast<String, dynamic>();
      _clientes
        ..clear()
        ..addAll(
          (cache['clientes'] as List).map(
            (item) => Cliente.fromJson((item as Map).cast<String, dynamic>()),
          ),
        );
      _productos
        ..clear()
        ..addAll(
          (cache['productos'] as List).map(
            (item) => Producto.fromJson((item as Map).cast<String, dynamic>()),
          ),
        );
    } on Object {
      // Si la caché local está dañada, se puede reconstruir al iniciar sesión.
    }
  }

  Future<void> sincronizarCatalogos() async {
    try {
      final clientes = await _listar('clientes');
      final productos = await _listar('productos');
      _clientes
        ..clear()
        ..addAll(clientes.map(Cliente.fromJson));
      _productos
        ..clear()
        ..addAll(productos.map(Producto.fromJson));
      final directorio = await getApplicationDocumentsDirectory();
      await File('${directorio.path}/catalogo_cache.json').writeAsString(
        jsonEncode({
          'clientes': _clientes.map((cliente) => cliente.toJson()).toList(),
          'productos': _productos.map((producto) => producto.toJson()).toList(),
        }),
      );
    } on DioException catch (error) {
      if (!_sinConexion(error)) throw _errorApi(error);
    }
  }

  Future<List<Map<String, dynamic>>> _listar(String ruta) async {
    final items = <Map<String, dynamic>>[];
    var pagina = 0;
    while (true) {
      final respuesta = await _dio.get<Map<String, dynamic>>(
        ruta,
        queryParameters: {'page': pagina, 'size': 200},
      );
      final datos = respuesta.data!;
      final lote = (datos['items'] as List).cast<Map<String, dynamic>>();
      items.addAll(lote);
      if (items.length >= (datos['total'] as int) || lote.isEmpty) return items;
      pagina++;
    }
  }

  @override
  List<Cliente> buscarClientes(String consulta) => _clientes
      .where(
        (c) =>
            c.activo &&
            '${c.nombre} ${c.numeroDocumento ?? ''}'.toLowerCase().contains(
              consulta.toLowerCase(),
            ),
      )
      .toList();

  @override
  List<Producto> buscarProductos(String consulta) => _productos
      .where(
        (p) =>
            p.activo &&
            '${p.nombre} ${p.codigo ?? ''}'.toLowerCase().contains(
              consulta.toLowerCase(),
            ),
      )
      .toList();

  @override
  Future<void> guardarCliente(Cliente cliente) async {
    final existente = _clientes.any((item) => item.id == cliente.id);
    _upsert(_clientes, cliente, (x) => x.id);
    final body = cliente.toJson()
      ..remove('creado_en')
      ..remove('actualizado_en');
    try {
      if (existente) {
        body.remove('id');
        body.remove('tipo_documento');
        body.remove('numero_documento');
        await _dio.patch(
          'clientes/${Uri.encodeComponent(cliente.id)}',
          data: body,
        );
      } else {
        await _dio.post('clientes', data: body);
      }
    } on DioException catch (error) {
      throw _errorApi(error);
    }
  }

  @override
  Future<void> guardarProducto(Producto producto) async {
    final existente = _productos.any((item) => item.id == producto.id);
    _upsert(_productos, producto, (x) => x.id);
    final cuerpo = {
      'codigo': producto.codigo,
      'nombre': producto.nombre,
      'tipo_precio': producto.tipoPrecio.name,
      'precio_con_igv': producto.precioConIgv.toStringAsFixed(2),
      'unidad_sunat': producto.unidadSunat.name,
    };
    try {
      if (existente) {
        await _dio.patch(
          'productos/${Uri.encodeComponent(producto.id)}',
          data: cuerpo,
        );
      } else {
        await _dio.post('productos', data: {'id': producto.id, ...cuerpo});
      }
    } on DioException catch (error) {
      throw _errorApi(error);
    }
  }

  void _upsert<T>(List<T> lista, T valor, String Function(T) id) {
    final indice = lista.indexWhere((item) => id(item) == id(valor));
    if (indice == -1) {
      lista.add(valor);
    } else {
      lista[indice] = valor;
    }
  }

  @override
  Future<ComprobanteVenta?> guardarVentaOffline(VentaNueva venta) async {
    final payload = venta.toJson();
    await db.guardarVenta(
      id: venta.id,
      tipo: venta.tipo.name,
      payload: jsonEncodeMap(payload),
    );
    await db.encolar(
      id: const Uuid().v4(),
      ventaId: venta.id,
      payload: jsonEncodeMap(payload),
    );
    return _sincronizar(esperando: venta.id);
  }

  @override
  Future<int> contarVentasPendientes() => db.contarPendientes();

  @override
  Future<void> intentarSincronizar() => _sincronizar();

  @override
  Future<List<ComprobanteVenta>> listarVentas() async {
    try {
      final respuesta = await _dio.get<Map<String, dynamic>>(
        'ventas',
        queryParameters: {'page': 0, 'size': 200},
      );
      final datos = respuesta.data!;
      final items = (datos['items'] as List)
          .cast<Map<String, dynamic>>();
      final ventas = items.map(_comprobanteDesdeJson).toList();
      for (final venta in ventas) {
        await db.guardarRespuestaServidor(
          ventaId: venta.id,
          serie: venta.serie,
          correlativo: venta.correlativo,
          estado: venta.serie == null
              ? 'PENDIENTE'
              : 'SINCRONIZADA',
          estadoSunat: venta.estado.name,
          fechaEmision: venta.fechaEmision?.toIso8601String().split('T').first,
          total: venta.total.toStringAsFixed(2),
        );
      }
      return ventas;
    } on DioException catch (error) {
      if (_sinConexion(error)) return _listarVentasLocales();
      throw _errorApi(error);
    }
  }

  Future<List<ComprobanteVenta>> _listarVentasLocales() async {
    final filas = await db.leerVentas();
    return [
      for (final fila in filas)
        ComprobanteVenta(
          id: fila.id,
          tipo: TipoVenta.values.byName(fila.tipo),
          total: fila.total == null
              ? Decimal.zero
              : Decimal.parse(fila.total!),
          estado: fila.estado == 'RECHAZADA'
              ? EstadoComprobante.RECHAZADA
              : fila.estado == 'EN_ATENCION'
                  ? EstadoComprobante.EN_ATENCION
                  : fila.serie == null
                      ? EstadoComprobante.SIN_NUMERO
                      : EstadoComprobante.EN_COLA,
          serie: fila.serie,
          correlativo: fila.correlativo,
          fechaEmision: fila.fechaEmision == null
              ? null
              : DateTime.tryParse(fila.fechaEmision!),
        ),
    ];
  }

  @override
  Future<ComprobanteVenta?> obtenerComprobante(String id) async {
    try {
      final cuerpo = await obtenerVenta(id);
      final comprobante = _comprobanteDesdeJson(cuerpo);
      await db.guardarRespuestaServidor(
        ventaId: id,
        serie: comprobante.serie,
        correlativo: comprobante.correlativo,
        estado: comprobante.serie == null ? 'PENDIENTE' : 'SINCRONIZADA',
        estadoSunat: comprobante.estado.name,
        fechaEmision:
            comprobante.fechaEmision?.toIso8601String().split('T').first,
        total: comprobante.total.toStringAsFixed(2),
      );
      return comprobante;
    } on ErrorApi catch (error) {
      if (error.estado == 404) return null;
      rethrow;
    }
  }

  /// Si `esperando` trae un id de venta, devuelve el comprobante que el
  /// servidor creó para esa venta. Antes la respuesta del POST se tiraba, así
  /// que la app nunca se enteraba de su serie ni su correlativo y la pantalla
  /// de comprobante decía "Sin número" aunque el servidor ya lo hubiera
  /// numerado: no se podía compartir el PDF de una venta recién hecha.
  Future<ComprobanteVenta?> _sincronizar({String? esperando}) async {
    ComprobanteVenta? buscado;
    final token = await _almacenToken.leer();
    if (token == null) return null;
    for (final pendiente in await db.leerPendientes()) {
      try {
        final respuesta = await _dio.post<Map<String, dynamic>>(
          'ventas',
          data: jsonDecodeMap(pendiente.payload),
        );
        final cuerpo = respuesta.data;
        if (cuerpo != null) {
          final comprobante = _comprobanteDesdeJson(cuerpo);
          await db.guardarRespuestaServidor(
            ventaId: pendiente.ventaId,
            serie: comprobante.serie,
            correlativo: comprobante.correlativo,
            estado: 'SINCRONIZADA',
            estadoSunat: comprobante.estado.name,
            fechaEmision:
                comprobante.fechaEmision?.toIso8601String().split('T').first,
            total: comprobante.total.toStringAsFixed(2),
          );
          if (pendiente.ventaId == esperando) buscado = comprobante;
        }
        await db.marcarSincronizada(pendiente.ventaId);
      } on DioException catch (error) {
        if (_sinConexion(error)) return buscado;
        final estado = error.response?.statusCode;
        // Un problema de sesión no dice nada sobre la venta. El 2026-12-15 el
        // token cumplió sus ocho horas, el servidor contestó 403, y como 403
        // caía en el tramo de abajo tres ventas buenas quedaron marcadas
        // RECHAZADA y fuera de la cola para siempre. Se quedan PENDIENTE: el
        // 401 ya hace que la app pida iniciar sesión, y al volver se reintentan.
        if (estado == 401 || estado == 403) return buscado;
        if (estado == 400 ||
            estado == 422 ||
            (estado != null && estado >= 400 && estado < 500)) {
          await db.marcarRechazada(pendiente.ventaId, _motivoRechazo(error));
          continue;
        }
        if (estado != null && estado >= 500) {
          final intentos = await db.incrementarIntentos(pendiente.ventaId);
          if (intentos >= 8) {
            await db.marcarEnAtencion(pendiente.ventaId);
            continue;
          }
          return buscado;
        }
        throw _errorApi(error);
      }
    }
    return buscado;
  }

  static ComprobanteVenta _comprobanteDesdeJson(Map<String, dynamic> json) =>
      ComprobanteVenta(
        id: json['id'] as String,
        tipo: TipoVenta.values.byName(json['tipo'] as String),
        total: Decimal.parse(json['total'] as String),
        estado: _estadoComprobante(json),
        serie: json['serie'] as String?,
        correlativo: json['correlativo'] as int?,
        fechaEmision: json['fecha_emision'] == null
            ? null
            : DateTime.tryParse(json['fecha_emision'] as String),
      );

  /// `sunat.estado` manda cuando dice REQUIERE_ATENCION, porque es el único
  /// aviso de que algo se trabó y `EstadoVenta` no lo representa.
  static EstadoComprobante _estadoComprobante(Map<String, dynamic> json) {
    final sunat = json['sunat'];
    if (sunat is Map<String, dynamic> &&
        sunat['estado'] == 'REQUIERE_ATENCION') {
      return EstadoComprobante.EN_ATENCION;
    }
    return switch (json['estado'] as String?) {
      'ACEPTADA' => EstadoComprobante.ACEPTADA,
      'RECHAZADA' => EstadoComprobante.RECHAZADA,
      'OBSERVADA' => EstadoComprobante.OBSERVADA,
      'ENVIADA' => EstadoComprobante.ENVIADA,
      'ANULADA' => EstadoComprobante.ANULADA,
      // NUMERADA ya tiene número y espera su turno hacia SUNAT.
      'NUMERADA' => EstadoComprobante.EN_COLA,
      // PENDIENTE llegó al servidor pero todavía no está numerada.
      _ => EstadoComprobante.SIN_NUMERO,
    };
  }

  Future<Map<String, dynamic>> vistaPrevia(VentaNueva venta) async =>
      _postVenta('ventas/vista-previa', venta.toJson());

  @override
  Future<List<VentaItemNueva>> itemsDelComprobante(String ventaId) async {
    final cuerpo = await obtenerVenta(ventaId);
    final items = (cuerpo['items'] as List?) ?? const [];
    return [
      for (final item in items.cast<Map<String, dynamic>>())
        VentaItemNueva(
          descripcion: (item['descripcion'] ?? '') as String,
          productoId: item['producto_id'] as String?,
          unidadSunat: UnidadSunat.values.byName(
            (item['unidad_sunat'] ?? 'UNIDAD') as String,
          ),
          anchoCm: _decimalOpcional(item['ancho_cm']),
          altoCm: _decimalOpcional(item['alto_cm']),
          cantidad: _decimalOpcional(item['cantidad']) ?? Decimal.one,
          // El original se devuelve con su precio unitario ya calculado, así que
          // la nota se arma SIEMPRE por unitario, cualquiera haya sido el modo
          // con el que se cargó la venta. Si se copiara el modo TOTAL habría que
          // recalcular el importe y los dos lados podrían no coincidir.
          modoPrecio: ModoPrecio.UNITARIO,
          precioUnitarioConIgv: _decimalOpcional(
            item['precio_unitario_con_igv'],
          ),
        ),
    ];
  }

  @override
  Future<ComprobanteVenta> crearNotaCredito(
    String ventaId,
    NotaCreditoNueva nota,
  ) async {
    final cuerpo = await _postVenta(
      'ventas/${Uri.encodeComponent(ventaId)}/nota-credito',
      nota.toJson(),
    );
    final comprobante = _comprobanteDesdeJson(cuerpo);
    // Se guarda igual que cualquier comprobante para que aparezca en la lista
    // sin tener que volver a pedirla al servidor.
    await db.guardarRespuestaServidor(
      ventaId: comprobante.id,
      serie: comprobante.serie,
      correlativo: comprobante.correlativo,
      estado: comprobante.serie == null ? 'PENDIENTE' : 'SINCRONIZADA',
      estadoSunat: comprobante.estado.name,
      fechaEmision: comprobante.fechaEmision
          ?.toIso8601String()
          .split('T')
          .first,
      total: comprobante.total.toStringAsFixed(2),
    );
    return comprobante;
  }

  static Decimal? _decimalOpcional(Object? valor) {
    if (valor == null) return null;
    return Decimal.tryParse(valor.toString());
  }

  Future<Map<String, dynamic>> obtenerVenta(String id) async =>
      _getMap('ventas/${Uri.encodeComponent(id)}');

  Future<Cliente> obtenerCliente(String id) async =>
      Cliente.fromJson(await _getMap('clientes/${Uri.encodeComponent(id)}'));

  Future<Producto> obtenerProducto(String id) async =>
      Producto.fromJson(await _getMap('productos/${Uri.encodeComponent(id)}'));

  Future<Map<String, dynamic>> convertirVenta(
    String id, {
    required String nuevoId,
    required TipoVenta tipo,
    String? clienteId,
  }) async {
    final cuerpo = <String, dynamic>{'nuevo_id': nuevoId, 'tipo': tipo.name};
    if (clienteId != null) cuerpo['cliente_id'] = clienteId;
    return _postVenta('ventas/${Uri.encodeComponent(id)}/convertir', cuerpo);
  }

  Future<Map<String, dynamic>> anularVenta(String id, String motivo) async =>
      _postVenta('ventas/${Uri.encodeComponent(id)}/anular', {
        'motivo': motivo,
      });

  Future<Map<String, dynamic>> consultarDocumento(
    String tipo,
    String numero,
  ) async => _getMap(
    'consultas/documento/${Uri.encodeComponent(tipo)}/${Uri.encodeComponent(numero)}',
  );

  Future<Map<String, dynamic>> _getMap(String ruta) async {
    try {
      final respuesta = await _dio.get<Map<String, dynamic>>(ruta);
      return respuesta.data!;
    } on DioException catch (error) {
      throw _errorApi(error);
    }
  }

  Future<Map<String, dynamic>> _postVenta(String ruta, Object data) async {
    try {
      final respuesta = await _dio.post<Map<String, dynamic>>(ruta, data: data);
      return respuesta.data!;
    } on DioException catch (error) {
      throw _errorApi(error);
    }
  }

  @override
  Future<ResultadoDescargaPdf> descargarPdf(
    ComprobanteVenta comprobante, {
    FormatoPdf formato = FormatoPdf.A4,
  }) async {
    if (comprobante.serie == null || comprobante.correlativo == null) {
      return const ResultadoDescargaPdf.sinNumeroLocal();
    }
    try {
      final respuesta = await _dio.get<List<int>>(
        'ventas/${Uri.encodeComponent(comprobante.id)}/pdf',
        queryParameters: {'formato': formato.name},
        options: Options(responseType: ResponseType.bytes),
      );
      return ResultadoDescargaPdf.pdf(Uint8List.fromList(respuesta.data!));
    } on DioException catch (error) {
      if (error.response?.statusCode == 409) {
        return const ResultadoDescargaPdf.sinNumeroServidor();
      }
      if (_sinConexion(error)) return const ResultadoDescargaPdf.sinRed();
      throw _errorApi(error);
    }
  }

  static String _normalizarBaseUrl(String url) =>
      url.endsWith('/') ? url : '$url/';

  static bool _sinConexion(DioException error) =>
      error.response == null &&
      error.type != DioExceptionType.cancel &&
      error.type != DioExceptionType.badResponse;

  static ErrorApi _errorApi(DioException error) {
    final estado = error.response?.statusCode;
    if (_sinConexion(error)) {
      return const ErrorApi(
        'No hay conexión. Inténtalo cuando vuelva la señal.',
      );
    }
    final data = error.response?.data;
    final mensaje = data is Map<String, dynamic>
        ? (data['detail'] ?? data['title'] ?? data['mensaje'])
        : null;
    if (estado == 401) {
      return const ErrorApi(
        'La sesión venció. Inicia sesión nuevamente.',
        estado: 401,
      );
    }
    if (estado == 409) {
      return const ErrorApi(
        'El servidor detectó un conflicto con los datos.',
        estado: 409,
      );
    }
    return ErrorApi(
      mensaje is String ? mensaje : 'No se pudo completar la solicitud.',
      estado: estado,
    );
  }

  static String _motivoRechazo(DioException error) {
    final datos = error.response?.data;
    if (datos is Map) {
      for (final clave in ['detail', 'title', 'codigo']) {
        final valor = datos[clave];
        if (valor is String && valor.isNotEmpty) return valor;
      }
    }
    final estado = error.response?.statusCode;
    return 'El servidor rechazó la venta (HTTP ${estado ?? 'desconocido'}).';
  }
}

String jsonEncodeMap(Map<String, dynamic> value) => jsonEncode(value);
Map<String, dynamic> jsonDecodeMap(String value) =>
    (jsonDecode(value) as Map).cast<String, dynamic>();

class TotalesVentaApi {
  const TotalesVentaApi({
    required this.opGravada,
    required this.igv,
    required this.total,
  });
  final Decimal opGravada;
  final Decimal igv;
  final Decimal total;

  factory TotalesVentaApi.fromJson(Map<String, dynamic> json) =>
      TotalesVentaApi(
        opGravada: Decimal.parse(json['op_gravada'] as String),
        igv: Decimal.parse(json['igv'] as String),
        total: Decimal.parse(json['total'] as String),
      );
}

final repositorioHttpProvider = Provider<RepositorioHttp>(
  (ref) =>
      throw StateError('RepositorioHttp debe configurarse en ProviderScope.'),
);
