import 'dart:convert';
import 'dart:typed_data';

import 'package:decimal/decimal.dart';
import 'package:dio/dio.dart';
import 'package:drift/native.dart';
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
    expect(sinNumero.tipo, ResultadoPdfTipo.sinNumero);

    dio.httpClientAdapter = AdaptadorHttpFalso(
      (_) async => throw DioException.connectionError(
        requestOptions: RequestOptions(path: '/ventas/venta-1/pdf'),
        reason: 'sin red',
      ),
    );
    final sinRed = await repo.descargarPdf(comprobante);
    expect(sinRed.tipo, ResultadoPdfTipo.sinRed);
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
}
