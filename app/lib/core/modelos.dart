// Enum names mirror the contract's exact wire values.
// ignore_for_file: constant_identifier_names
import 'package:decimal/decimal.dart';
import 'dart:typed_data';

enum TipoDocumento { DNI, RUC, CE, SIN_DOCUMENTO }

enum TipoPrecio { POR_UNIDAD, POR_PIE2 }

enum UnidadSunat { UNIDAD, METRO, SERVICIO }

enum TipoVenta { COTIZACION, BOLETA, FACTURA }

enum EstadoVenta {
  COTIZACION,
  PENDIENTE,
  NUMERADA,
  ENVIADA,
  ACEPTADA,
  OBSERVADA,
  RECHAZADA,
  ANULADA,
}

enum FormaPago { CONTADO, CREDITO }

enum ModoPrecio { UNITARIO, TOTAL }

enum EstadoComprobante {
  EN_COLA,
  SIN_NUMERO,
  ACEPTADA,
  RECHAZADA,
  OBSERVADA,
  ENVIADA,
  EN_ATENCION,
  ANULADA,
}

/// Los tres formatos de representación impresa que el backend ya sabe
/// dibujar (`GET /ventas/{id}/pdf?formato=`). Los dos tickets son los dos
/// anchos de papel térmico que existen en el mercado: 80 mm es la impresora
/// de mostrador, 58 mm la portátil chica.
enum FormatoPdf {
  A4('A4', 'Hoja A4'),
  TICKET_80('80 mm', 'Ticket térmico 80 mm'),
  TICKET_58('58 mm', 'Ticket térmico 58 mm');

  const FormatoPdf(this.etiqueta, this.descripcion);

  /// Texto corto, para que los tres entren en el selector de un celular.
  final String etiqueta;
  final String descripcion;
}

enum ResultadoPdfTipo {
  pdf,
  sinNumero,
  sinNumeroLocal,
  sinNumeroServidor,
  sinRed,
}

class ResultadoDescargaPdf {
  const ResultadoDescargaPdf._({required this.tipo, this.bytes});

  const ResultadoDescargaPdf.pdf(Uint8List bytes)
    : this._(tipo: ResultadoPdfTipo.pdf, bytes: bytes);
  const ResultadoDescargaPdf.sinNumero()
    : this._(tipo: ResultadoPdfTipo.sinNumero);
  const ResultadoDescargaPdf.sinNumeroLocal()
    : this._(tipo: ResultadoPdfTipo.sinNumeroLocal);
  const ResultadoDescargaPdf.sinNumeroServidor()
    : this._(tipo: ResultadoPdfTipo.sinNumeroServidor);
  const ResultadoDescargaPdf.sinRed() : this._(tipo: ResultadoPdfTipo.sinRed);

  final ResultadoPdfTipo tipo;
  final Uint8List? bytes;
}

class ComprobanteVenta {
  const ComprobanteVenta({
    required this.id,
    required this.tipo,
    required this.total,
    required this.estado,
    this.serie,
    this.correlativo,
    this.fechaEmision,
  });

  final String id;
  final TipoVenta tipo;
  final Decimal total;
  final EstadoComprobante estado;
  final String? serie;
  final int? correlativo;
  final DateTime? fechaEmision;

  String get tipoNombre => switch (tipo) {
    TipoVenta.BOLETA => 'Boleta',
    TipoVenta.FACTURA => 'Factura',
    TipoVenta.COTIZACION => 'Cotización',
  };

  String get serieCorrelativo => serie != null && correlativo != null
      ? '$serie-${correlativo.toString().padLeft(8, '0')}'
      : 'Sin número';

  String get estadoNombre => switch (estado) {
    EstadoComprobante.EN_COLA => 'En cola',
    EstadoComprobante.SIN_NUMERO => 'Sin número',
    EstadoComprobante.ACEPTADA => 'Aceptada por SUNAT',
    EstadoComprobante.RECHAZADA => 'Rechazada',
    EstadoComprobante.OBSERVADA => 'Observada',
    EstadoComprobante.ENVIADA => 'Enviada',
    EstadoComprobante.EN_ATENCION => 'En atención',
    EstadoComprobante.ANULADA => 'Anulada',
  };
}

class VentaItemNueva {
  const VentaItemNueva({
    required this.descripcion,
    required this.cantidad,
    required this.modoPrecio,
    this.productoId,
    this.unidadSunat = UnidadSunat.UNIDAD,
    this.anchoCm,
    this.altoCm,
    this.precioUnitarioConIgv,
    this.importeConIgv,
  });
  final String descripcion;
  final String? productoId;
  final UnidadSunat unidadSunat;
  final Decimal? anchoCm, altoCm;
  final Decimal cantidad;
  final ModoPrecio modoPrecio;
  final Decimal? precioUnitarioConIgv;
  final Decimal? importeConIgv;
  Map<String, dynamic> toJson() => {
    if (productoId != null) 'producto_id': productoId,
    'descripcion': descripcion,
    'unidad_sunat': unidadSunat.name,
    if (anchoCm != null) 'ancho_cm': anchoCm!.toString(),
    if (altoCm != null) 'alto_cm': altoCm!.toString(),
    'cantidad': cantidad.toString(),
    'modo_precio': modoPrecio.name,
    if (precioUnitarioConIgv != null)
      'precio_unitario_con_igv': precioUnitarioConIgv!.toStringAsFixed(6),
    if (importeConIgv != null)
      'importe_con_igv': importeConIgv!.toStringAsFixed(2),
  };
}

class VentaNueva {
  const VentaNueva({
    required this.id,
    required this.tipo,
    required this.clienteId,
    required this.formaPago,
    required this.items,
    this.cuotas = const [],
    this.usarDireccion = 'CLIENTE',
    this.observacion,
    this.creadoOfflineEn,
  });
  final String id, clienteId;
  final TipoVenta tipo;
  final FormaPago formaPago;
  final List<VentaItemNueva> items;
  final List<Cuota> cuotas;
  final String usarDireccion;
  final String? observacion;
  final DateTime? creadoOfflineEn;
  Map<String, dynamic> toJson() => {
    'id': id,
    'tipo': tipo.name,
    'cliente_id': clienteId,
    'forma_pago': formaPago.name,
    'items': items.map((item) => item.toJson()).toList(),
    'cuotas': cuotas.map((cuota) => cuota.toJson()).toList(),
    'usar_direccion': usarDireccion,
    'observacion': observacion,
    'creado_offline_en': creadoOfflineEn?.toIso8601String(),
  };
}

class Cuota {
  const Cuota({
    required this.numero,
    required this.monto,
    required this.fechaVencimiento,
    this.pagadaEn,
  });

  final int numero;
  final Decimal monto;
  final DateTime fechaVencimiento;
  final DateTime? pagadaEn;

  Map<String, dynamic> toJson() => {
    'numero': numero,
    'monto': monto.toStringAsFixed(2),
    'fecha_vencimiento': fechaVencimiento.toIso8601String().split('T').first,
  };
}

class Cliente {
  const Cliente({
    required this.id,
    required this.tipoDocumento,
    required this.numeroDocumento,
    required this.nombre,
    this.direccion,
    this.telefono,
    this.correo,
    this.frecuente = false,
    this.activo = true,
    required this.creadoEn,
    required this.actualizadoEn,
  });
  final String id, nombre;
  final TipoDocumento tipoDocumento;
  final String? numeroDocumento, direccion, telefono, correo;
  final bool frecuente, activo;
  final DateTime creadoEn, actualizadoEn;
  factory Cliente.fromJson(Map<String, dynamic> j) => Cliente(
    id: j['id'],
    tipoDocumento: TipoDocumento.values.byName(j['tipo_documento']),
    numeroDocumento: j['numero_documento'],
    nombre: j['nombre'],
    direccion: j['direccion'],
    telefono: j['telefono'],
    correo: j['correo'],
    frecuente: j['frecuente'] ?? false,
    activo: j['activo'] ?? true,
    creadoEn: DateTime.parse(j['creado_en']),
    actualizadoEn: DateTime.parse(j['actualizado_en']),
  );
  Map<String, dynamic> toJson() => {
    'id': id,
    'tipo_documento': tipoDocumento.name,
    'numero_documento': numeroDocumento,
    'nombre': nombre,
    'direccion': direccion,
    'telefono': telefono,
    'correo': correo,
    'frecuente': frecuente,
    'activo': activo,
    'creado_en': creadoEn.toIso8601String(),
    'actualizado_en': actualizadoEn.toIso8601String(),
  };
}

class Producto {
  const Producto({
    required this.id,
    this.codigo,
    required this.nombre,
    required this.tipoPrecio,
    required this.precioConIgv,
    this.unidadSunat = UnidadSunat.UNIDAD,
    this.activo = true,
    required this.creadoEn,
    required this.actualizadoEn,
  });
  final String id, nombre;
  final String? codigo;
  final TipoPrecio tipoPrecio;
  final Decimal precioConIgv;
  final UnidadSunat unidadSunat;
  final bool activo;
  final DateTime creadoEn, actualizadoEn;
  factory Producto.fromJson(Map<String, dynamic> j) => Producto(
    id: j['id'],
    codigo: j['codigo'],
    nombre: j['nombre'],
    tipoPrecio: TipoPrecio.values.byName(j['tipo_precio']),
    precioConIgv: Decimal.parse(j['precio_con_igv']),
    unidadSunat: UnidadSunat.values.byName(j['unidad_sunat'] ?? 'UNIDAD'),
    activo: j['activo'] ?? true,
    creadoEn: DateTime.parse(j['creado_en']),
    actualizadoEn: DateTime.parse(j['actualizado_en']),
  );
  Map<String, dynamic> toJson() => {
    'id': id,
    'codigo': codigo,
    'nombre': nombre,
    'tipo_precio': tipoPrecio.name,
    'precio_con_igv': precioConIgv.toStringAsFixed(2),
    'unidad_sunat': unidadSunat.name,
    'afectacion_igv': 'GRAVADO',
    'activo': activo,
    'creado_en': creadoEn.toIso8601String(),
    'actualizado_en': actualizadoEn.toIso8601String(),
  };
}
