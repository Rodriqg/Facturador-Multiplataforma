import 'dart:convert';
import 'dart:typed_data';

import 'package:decimal/decimal.dart';
import 'package:dio/dio.dart';
import 'package:drift/native.dart';
import 'package:facturador/core/comprobante.dart';
import 'package:facturador/core/db/base_datos.dart';
import 'package:facturador/core/modelos.dart';
import 'package:facturador/core/repositorio_http.dart';
import 'package:flutter_test/flutter_test.dart';

class TokenMemoria implements AlmacenToken {
  String? valor;
  @override
  Future<String?> leer() async => valor;
  @override
  Future<void> guardar(String token) async => valor = token;
  @override
  Future<void> borrar() async => valor = null;
}

class AdaptadorHttpFalso implements HttpClientAdapter {
  AdaptadorHttpFalso(this.responder);
  final Future<ResponseBody> Function(RequestOptions) responder;
  final solicitudes = <RequestOptions>[];

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<Uint8List>? requestStream,
    Future<void>? cancelFuture,
  ) async {
    solicitudes.add(options);
    return responder(options);
  }

  @override
  void close({bool force = false}) {}
}

ResponseBody jsonResponse(Object body, {int status = 200}) =>
    ResponseBody.fromString(
      jsonEncode(body),
      status,
      headers: {
        Headers.contentTypeHeader: [Headers.jsonContentType],
      },
    );

void main() {
  test(
    'convierte importes string de la respuesta del backend a Decimal exacto',
    () {
      const cuerpo = '''
    {
      "op_gravada": "104.24",
      "igv": "18.76",
      "total": "123.00"
    }
    ''';
      final totales = TotalesVentaApi.fromJson(
        (jsonDecode(cuerpo) as Map).cast<String, dynamic>(),
      );
      expect(totales.opGravada, Decimal.parse('104.24'));
      expect(totales.igv, Decimal.parse('18.76'));
      expect(totales.total, Decimal.parse('123.00'));
    },
  );

  test(
    'adjunta el JWT en las llamadas autenticadas y borra token al recibir 401',
    () async {
      final token = TokenMemoria()..valor = 'jwt-de-prueba';
      final adapter = AdaptadorHttpFalso(
        (_) async => jsonResponse({'title': 'No autorizado'}, status: 401),
      );
      final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
        ..httpClientAdapter = adapter;
      final repo = RepositorioHttp(
        db: AppDatabase(NativeDatabase.memory()),
        dio: dio,
        almacenToken: token,
      );
      addTearDown(repo.db.close);
      addTearDown(repo.dispose);

      await expectLater(repo.obtenerVenta('id'), throwsA(isA<ErrorApi>()));
      expect(
        adapter.solicitudes.single.headers['Authorization'],
        'Bearer jwt-de-prueba',
      );
      expect(adapter.solicitudes.single.uri.path, '/api/v1/ventas/id');
      expect(token.valor, isNull);
    },
  );

  test('el PDF distingue 409 de un error de conexión', () async {
    final db = AppDatabase(NativeDatabase.memory());
    addTearDown(db.close);
    final token = TokenMemoria()..valor = 'jwt';
    final adapter = AdaptadorHttpFalso(
      (_) async => jsonResponse({}, status: 409),
    );
    final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
      ..httpClientAdapter = adapter;
    final repo = RepositorioHttp(db: db, dio: dio, almacenToken: token);
    final comprobante = ComprobanteVenta(
      id: 'venta-1',
      tipo: TipoVenta.BOLETA,
      total: Decimal.parse('123.00'),
      estado: EstadoComprobante.ENVIADA,
      serie: 'B001',
      correlativo: 12,
    );

    final sinNumero = await repo.descargarPdf(comprobante);
    expect(sinNumero.tipo, ResultadoPdfTipo.sinNumeroServidor);

    dio.httpClientAdapter = AdaptadorHttpFalso(
      (_) async => throw DioException.connectionError(
        requestOptions: RequestOptions(path: '/ventas/venta-1/pdf'),
        reason: 'sin red',
      ),
    );
    final sinRed = await repo.descargarPdf(comprobante);
    expect(sinRed.tipo, ResultadoPdfTipo.sinRed);
  });

  test('el formato elegido viaja al servidor, no siempre A4', () async {
    // El backend dibuja A4, TICKET_80 y TICKET_58 desde siempre; la app pedía
    // `formato: 'A4'` fijo, así que el ticket térmico no se podía imprimir.
    final db = AppDatabase(NativeDatabase.memory());
    addTearDown(db.close);
    final adapter = AdaptadorHttpFalso(
      (_) async => ResponseBody.fromBytes([37, 80, 68, 70], 200),
    );
    final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
      ..httpClientAdapter = adapter;
    final repo = RepositorioHttp(
      db: db,
      dio: dio,
      almacenToken: TokenMemoria()..valor = 'jwt',
    );
    addTearDown(repo.dispose);
    final comprobante = ComprobanteVenta(
      id: 'venta-9',
      tipo: TipoVenta.BOLETA,
      total: Decimal.parse('211.00'),
      estado: EstadoComprobante.EN_COLA,
      serie: 'B001',
      correlativo: 9,
    );

    for (final formato in FormatoPdf.values) {
      final resultado = await repo.descargarPdf(comprobante, formato: formato);
      expect(resultado.tipo, ResultadoPdfTipo.pdf);
    }

    expect(
      adapter.solicitudes.map((s) => s.queryParameters['formato']).toList(),
      ['A4', 'TICKET_80', 'TICKET_58'],
    );
  });

  test('el PDF compartido lleva el nombre del comprobante', () {
    expect(
      nombreArchivoComprobante(
        ComprobanteVenta(
          id: 'venta-9',
          tipo: TipoVenta.BOLETA,
          total: Decimal.parse('211.00'),
          estado: EstadoComprobante.EN_COLA,
          serie: 'B001',
          correlativo: 9,
        ),
      ),
      'B001-00000009.pdf',
    );
  });

  test('sin token deja la venta en cola local sin intentar enviar', () async {
    final db = AppDatabase(NativeDatabase.memory());
    addTearDown(db.close);
    final adapter = AdaptadorHttpFalso((_) async => jsonResponse({}));
    final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
      ..httpClientAdapter = adapter;
    final repo = RepositorioHttp(
      db: db,
      dio: dio,
      almacenToken: TokenMemoria(),
    );
    final venta = VentaNueva(
      id: 'venta-local',
      tipo: TipoVenta.BOLETA,
      clienteId: 'cliente-1',
      formaPago: FormaPago.CONTADO,
      items: [
        VentaItemNueva(
          descripcion: 'Espejo',
          cantidad: Decimal.one,
          modoPrecio: ModoPrecio.UNITARIO,
          precioUnitarioConIgv: Decimal.parse('123.00'),
        ),
      ],
    );

    await repo.guardarVentaOffline(venta);

    expect(await repo.contarVentasPendientes(), 1);
    expect(adapter.solicitudes, isEmpty);
  });

  test('un rechazo 422 no bloquea la siguiente venta de la cola', () async {
    final db = AppDatabase(NativeDatabase.memory());
    addTearDown(db.close);
    final token = TokenMemoria()..valor = 'jwt';
    late AdaptadorHttpFalso adapter;
    adapter = AdaptadorHttpFalso((_) async {
      if (adapter.solicitudes.length == 1) {
        return jsonResponse({
          'type': 'about:blank',
          'title': 'Regla inválida',
          'detail': 'El crédito requiere cuotas',
          'codigo': 'VENTA_INVALIDA',
        }, status: 422);
      }
      return jsonResponse({
        'id': 'venta-valida',
        'tipo': 'BOLETA',
        'estado': 'NUMERADA',
        'serie': 'B001',
        'correlativo': 8,
        'total': '123.00',
      }, status: 201);
    });
    final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
      ..httpClientAdapter = adapter;
    final repo = RepositorioHttp(db: db, dio: dio, almacenToken: token);
    addTearDown(repo.dispose);
    for (final id in ['venta-rechazada', 'venta-valida']) {
      await db.guardarVenta(id: id, tipo: 'BOLETA', payload: '{}');
      await db.encolar(id: 'cola-$id', ventaId: id, payload: '{}');
    }

    await repo.intentarSincronizar();

    expect(adapter.solicitudes, hasLength(2));
    final locales = {
      for (final venta in await db.leerVentas()) venta.id: venta,
    };
    expect(locales['venta-rechazada']?.estado, 'RECHAZADA');
    expect(locales['venta-valida']?.estado, 'SINCRONIZADA');
    expect(await db.contarPendientes(), 0);
    final filaRechazada = (await db.select(db.colaSincronizacion).get())
        .singleWhere((fila) => fila.ventaId == 'venta-rechazada');
    expect(filaRechazada.estado, 'RECHAZADA');
    expect(filaRechazada.ultimoIntento, 'El crédito requiere cuotas');
  });

  test(
    'un 500 alcanza ocho intentos y queda en atención sin reintentarse',
    () async {
      final db = AppDatabase(NativeDatabase.memory());
      addTearDown(db.close);
      final adapter = AdaptadorHttpFalso(
        (_) async => jsonResponse({'title': 'Error temporal'}, status: 500),
      );
      final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
        ..httpClientAdapter = adapter;
      final repo = RepositorioHttp(
        db: db,
        dio: dio,
        almacenToken: TokenMemoria()..valor = 'jwt',
      );
      addTearDown(repo.dispose);
      await db.guardarVenta(id: 'venta-500', tipo: 'BOLETA', payload: '{}');
      await db.encolar(id: 'cola-500', ventaId: 'venta-500', payload: '{}');

      for (var intento = 0; intento < 8; intento++) {
        await repo.intentarSincronizar();
      }
      await repo.intentarSincronizar();

      expect(adapter.solicitudes, hasLength(8));
      expect(await db.contarPendientes(), 0);
      expect((await db.leerVentas()).single.estado, 'EN_ATENCION');
      final fila = (await db.select(db.colaSincronizacion).get()).single;
      expect(fila.intentos, 8);
      expect(fila.estado, 'EN_ATENCION');
    },
  );

  test(
    'sin red conserva la venta pendiente sin propagar excepción de Dio',
    () async {
      final db = AppDatabase(NativeDatabase.memory());
      addTearDown(db.close);
      final adapter = AdaptadorHttpFalso(
        (_) async => throw DioException.connectionError(
          requestOptions: RequestOptions(path: 'ventas'),
          reason: 'sin red',
        ),
      );
      final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
        ..httpClientAdapter = adapter;
      final repo = RepositorioHttp(
        db: db,
        dio: dio,
        almacenToken: TokenMemoria()..valor = 'jwt',
      );

      await expectLater(
        repo.guardarVentaOffline(
          VentaNueva(
            id: 'venta-pendiente',
            tipo: TipoVenta.BOLETA,
            clienteId: 'cliente-1',
            formaPago: FormaPago.CONTADO,
            items: [
              VentaItemNueva(
                descripcion: 'Vidrio',
                cantidad: Decimal.one,
                modoPrecio: ModoPrecio.UNITARIO,
                precioUnitarioConIgv: Decimal.parse('1.00'),
              ),
            ],
          ),
        ),
        completes,
      );

      expect(adapter.solicitudes, hasLength(1));
      expect(await repo.contarVentasPendientes(), 1);
    },
  );

  test('una venta sincronizada vuelve con su serie y su correlativo', () async {
    final db = AppDatabase(NativeDatabase.memory());
    final token = TokenMemoria()..valor = 'jwt-de-prueba';
    final adapter = AdaptadorHttpFalso(
      (opciones) async => jsonResponse({
        'id': 'venta-1',
        'tipo': 'BOLETA',
        'estado': 'NUMERADA',
        'serie': 'B001',
        'correlativo': 7,
        'op_gravada': '178.81',
        'igv': '32.19',
        'total': '211.00',
      }, status: 201),
    );
    final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
      ..httpClientAdapter = adapter;
    final repo = RepositorioHttp(db: db, dio: dio, almacenToken: token);
    addTearDown(db.close);
    addTearDown(repo.dispose);

    final comprobante = await repo.guardarVentaOffline(
      VentaNueva(
        id: 'venta-1',
        tipo: TipoVenta.BOLETA,
        clienteId: 'cliente-1',
        formaPago: FormaPago.CONTADO,
        items: const [],
      ),
    );

    // Sin esto la app mostraba "Sin número" y no dejaba compartir el PDF de
    // una venta que el servidor ya había numerado.
    expect(comprobante, isNotNull);
    expect(comprobante!.serie, 'B001');
    expect(comprobante.correlativo, 7);
    expect(comprobante.serieCorrelativo, 'B001-00000007');
    expect(comprobante.total, Decimal.parse('211.00'));
    expect(comprobante.estado, EstadoComprobante.EN_COLA);

    final fila = (await db.leerVentas()).single;
    expect(fila.serie, 'B001');
    expect(fila.correlativo, 7);

    final recuperado = await repo.obtenerComprobante('venta-1');
    expect(recuperado, isNotNull);
    expect(recuperado!.serie, 'B001');
    expect(recuperado.correlativo, 7);
  });

  test(
    'una sesión vencida deja la venta pendiente y se reenvía al volver a entrar',
    () async {
      // El 2026-12-15 el token cumplió sus ocho horas, el servidor contestó
      // 403 y la app dio por rechazadas tres ventas buenas. Eran de prueba.
      final db = AppDatabase(NativeDatabase.memory());
      addTearDown(db.close);
      var sesionVencida = true;
      final adapter = AdaptadorHttpFalso((_) async {
        if (sesionVencida) {
          return jsonResponse({'title': 'No autorizado'}, status: 403);
        }
        return jsonResponse({
          'id': 'venta-403',
          'tipo': 'BOLETA',
          'estado': 'NUMERADA',
          'serie': 'B001',
          'correlativo': 4,
          'total': '211.00',
        }, status: 201);
      });
      final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
        ..httpClientAdapter = adapter;
      final repo = RepositorioHttp(
        db: db,
        dio: dio,
        almacenToken: TokenMemoria()..valor = 'jwt-vencido',
      );
      addTearDown(repo.dispose);
      await db.guardarVenta(id: 'venta-403', tipo: 'BOLETA', payload: '{}');
      await db.encolar(id: 'cola-403', ventaId: 'venta-403', payload: '{}');

      await repo.intentarSincronizar();

      expect(adapter.solicitudes, hasLength(1));
      expect((await db.leerVentas()).single.estado, 'PENDIENTE');
      expect(await db.contarPendientes(), 1);

      sesionVencida = false;
      await repo.intentarSincronizar();

      expect(await db.contarPendientes(), 0);
      final fila = (await db.leerVentas()).single;
      expect(fila.estado, 'SINCRONIZADA');
      expect(fila.serie, 'B001');
      expect(fila.correlativo, 4);
    },
  );

  test('cerrar sesión borra el token y pide volver a entrar', () async {
    final db = AppDatabase(NativeDatabase.memory());
    addTearDown(db.close);
    final token = TokenMemoria()..valor = 'jwt';
    final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
      ..httpClientAdapter = AdaptadorHttpFalso((_) async => jsonResponse({}));
    final repo = RepositorioHttp(db: db, dio: dio, almacenToken: token);
    addTearDown(repo.dispose);
    final aviso = expectLater(repo.sesionExpirada, emits(anything));

    await repo.cerrarSesion();

    expect(token.valor, isNull);
    await aviso;
  });

  test('una venta que no sincroniza vuelve sin comprobante', () async {
    final db = AppDatabase(NativeDatabase.memory());
    final token = TokenMemoria()..valor = 'jwt-de-prueba';
    final adapter = AdaptadorHttpFalso(
      (_) async => throw DioException.connectionError(
        requestOptions: RequestOptions(path: 'ventas'),
        reason: 'sin red',
      ),
    );
    final dio = Dio(BaseOptions(baseUrl: 'https://api.example.test/api/v1'))
      ..httpClientAdapter = adapter;
    final repo = RepositorioHttp(db: db, dio: dio, almacenToken: token);
    addTearDown(db.close);
    addTearDown(repo.dispose);

    final comprobante = await repo.guardarVentaOffline(
      VentaNueva(
        id: 'venta-2',
        tipo: TipoVenta.BOLETA,
        clienteId: 'cliente-1',
        formaPago: FormaPago.CONTADO,
        items: const [],
      ),
    );

    expect(comprobante, isNull);
    expect(await db.contarPendientes(), 1);
  });
}
