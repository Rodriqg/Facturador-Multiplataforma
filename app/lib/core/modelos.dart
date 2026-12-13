// Enum names mirror the contract's exact wire values.
// ignore_for_file: constant_identifier_names
import 'package:decimal/decimal.dart';

enum TipoDocumento { DNI, RUC, CE, SIN_DOCUMENTO }

enum TipoPrecio { POR_UNIDAD, POR_PIE2 }

enum UnidadSunat { UNIDAD, METRO, SERVICIO }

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
