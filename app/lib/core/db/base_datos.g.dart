// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'base_datos.dart';

// ignore_for_file: type=lint
class $VentasLocalesTable extends VentasLocales
    with TableInfo<$VentasLocalesTable, VentasLocale> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $VentasLocalesTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _tipoMeta = const VerificationMeta('tipo');
  @override
  late final GeneratedColumn<String> tipo = GeneratedColumn<String>(
    'tipo',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _payloadMeta = const VerificationMeta(
    'payload',
  );
  @override
  late final GeneratedColumn<String> payload = GeneratedColumn<String>(
    'payload',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _estadoMeta = const VerificationMeta('estado');
  @override
  late final GeneratedColumn<String> estado = GeneratedColumn<String>(
    'estado',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
    defaultValue: const Constant('PENDIENTE'),
  );
  static const VerificationMeta _serieMeta = const VerificationMeta('serie');
  @override
  late final GeneratedColumn<String> serie = GeneratedColumn<String>(
    'serie',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _correlativoMeta = const VerificationMeta(
    'correlativo',
  );
  @override
  late final GeneratedColumn<int> correlativo = GeneratedColumn<int>(
    'correlativo',
    aliasedName,
    true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _estadoSunatMeta = const VerificationMeta(
    'estadoSunat',
  );
  @override
  late final GeneratedColumn<String> estadoSunat = GeneratedColumn<String>(
    'estado_sunat',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _fechaEmisionMeta = const VerificationMeta(
    'fechaEmision',
  );
  @override
  late final GeneratedColumn<String> fechaEmision = GeneratedColumn<String>(
    'fecha_emision',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _totalMeta = const VerificationMeta('total');
  @override
  late final GeneratedColumn<String> total = GeneratedColumn<String>(
    'total',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _creadoEnMeta = const VerificationMeta(
    'creadoEn',
  );
  @override
  late final GeneratedColumn<String> creadoEn = GeneratedColumn<String>(
    'creado_en',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    tipo,
    payload,
    estado,
    serie,
    correlativo,
    estadoSunat,
    fechaEmision,
    total,
    creadoEn,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'ventas_locales';
  @override
  VerificationContext validateIntegrity(
    Insertable<VentasLocale> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('tipo')) {
      context.handle(
        _tipoMeta,
        tipo.isAcceptableOrUnknown(data['tipo']!, _tipoMeta),
      );
    } else if (isInserting) {
      context.missing(_tipoMeta);
    }
    if (data.containsKey('payload')) {
      context.handle(
        _payloadMeta,
        payload.isAcceptableOrUnknown(data['payload']!, _payloadMeta),
      );
    } else if (isInserting) {
      context.missing(_payloadMeta);
    }
    if (data.containsKey('estado')) {
      context.handle(
        _estadoMeta,
        estado.isAcceptableOrUnknown(data['estado']!, _estadoMeta),
      );
    }
    if (data.containsKey('serie')) {
      context.handle(
        _serieMeta,
        serie.isAcceptableOrUnknown(data['serie']!, _serieMeta),
      );
    }
    if (data.containsKey('correlativo')) {
      context.handle(
        _correlativoMeta,
        correlativo.isAcceptableOrUnknown(
          data['correlativo']!,
          _correlativoMeta,
        ),
      );
    }
    if (data.containsKey('estado_sunat')) {
      context.handle(
        _estadoSunatMeta,
        estadoSunat.isAcceptableOrUnknown(
          data['estado_sunat']!,
          _estadoSunatMeta,
        ),
      );
    }
    if (data.containsKey('fecha_emision')) {
      context.handle(
        _fechaEmisionMeta,
        fechaEmision.isAcceptableOrUnknown(
          data['fecha_emision']!,
          _fechaEmisionMeta,
        ),
      );
    }
    if (data.containsKey('total')) {
      context.handle(
        _totalMeta,
        total.isAcceptableOrUnknown(data['total']!, _totalMeta),
      );
    }
    if (data.containsKey('creado_en')) {
      context.handle(
        _creadoEnMeta,
        creadoEn.isAcceptableOrUnknown(data['creado_en']!, _creadoEnMeta),
      );
    } else if (isInserting) {
      context.missing(_creadoEnMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  VentasLocale map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return VentasLocale(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      tipo: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}tipo'],
      )!,
      payload: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}payload'],
      )!,
      estado: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}estado'],
      )!,
      serie: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}serie'],
      ),
      correlativo: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}correlativo'],
      ),
      estadoSunat: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}estado_sunat'],
      ),
      fechaEmision: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}fecha_emision'],
      ),
      total: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}total'],
      ),
      creadoEn: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}creado_en'],
      )!,
    );
  }

  @override
  $VentasLocalesTable createAlias(String alias) {
    return $VentasLocalesTable(attachedDatabase, alias);
  }
}

class VentasLocale extends DataClass implements Insertable<VentasLocale> {
  final String id;
  final String tipo;
  final String payload;
  final String estado;
  final String? serie;
  final int? correlativo;
  final String? estadoSunat;
  final String? fechaEmision;
  final String? total;
  final String creadoEn;
  const VentasLocale({
    required this.id,
    required this.tipo,
    required this.payload,
    required this.estado,
    this.serie,
    this.correlativo,
    this.estadoSunat,
    this.fechaEmision,
    this.total,
    required this.creadoEn,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['tipo'] = Variable<String>(tipo);
    map['payload'] = Variable<String>(payload);
    map['estado'] = Variable<String>(estado);
    if (!nullToAbsent || serie != null) {
      map['serie'] = Variable<String>(serie);
    }
    if (!nullToAbsent || correlativo != null) {
      map['correlativo'] = Variable<int>(correlativo);
    }
    if (!nullToAbsent || estadoSunat != null) {
      map['estado_sunat'] = Variable<String>(estadoSunat);
    }
    if (!nullToAbsent || fechaEmision != null) {
      map['fecha_emision'] = Variable<String>(fechaEmision);
    }
    if (!nullToAbsent || total != null) {
      map['total'] = Variable<String>(total);
    }
    map['creado_en'] = Variable<String>(creadoEn);
    return map;
  }

  VentasLocalesCompanion toCompanion(bool nullToAbsent) {
    return VentasLocalesCompanion(
      id: Value(id),
      tipo: Value(tipo),
      payload: Value(payload),
      estado: Value(estado),
      serie: serie == null && nullToAbsent
          ? const Value.absent()
          : Value(serie),
      correlativo: correlativo == null && nullToAbsent
          ? const Value.absent()
          : Value(correlativo),
      estadoSunat: estadoSunat == null && nullToAbsent
          ? const Value.absent()
          : Value(estadoSunat),
      fechaEmision: fechaEmision == null && nullToAbsent
          ? const Value.absent()
          : Value(fechaEmision),
      total: total == null && nullToAbsent
          ? const Value.absent()
          : Value(total),
      creadoEn: Value(creadoEn),
    );
  }

  factory VentasLocale.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return VentasLocale(
      id: serializer.fromJson<String>(json['id']),
      tipo: serializer.fromJson<String>(json['tipo']),
      payload: serializer.fromJson<String>(json['payload']),
      estado: serializer.fromJson<String>(json['estado']),
      serie: serializer.fromJson<String?>(json['serie']),
      correlativo: serializer.fromJson<int?>(json['correlativo']),
      estadoSunat: serializer.fromJson<String?>(json['estadoSunat']),
      fechaEmision: serializer.fromJson<String?>(json['fechaEmision']),
      total: serializer.fromJson<String?>(json['total']),
      creadoEn: serializer.fromJson<String>(json['creadoEn']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'tipo': serializer.toJson<String>(tipo),
      'payload': serializer.toJson<String>(payload),
      'estado': serializer.toJson<String>(estado),
      'serie': serializer.toJson<String?>(serie),
      'correlativo': serializer.toJson<int?>(correlativo),
      'estadoSunat': serializer.toJson<String?>(estadoSunat),
      'fechaEmision': serializer.toJson<String?>(fechaEmision),
      'total': serializer.toJson<String?>(total),
      'creadoEn': serializer.toJson<String>(creadoEn),
    };
  }

  VentasLocale copyWith({
    String? id,
    String? tipo,
    String? payload,
    String? estado,
    Value<String?> serie = const Value.absent(),
    Value<int?> correlativo = const Value.absent(),
    Value<String?> estadoSunat = const Value.absent(),
    Value<String?> fechaEmision = const Value.absent(),
    Value<String?> total = const Value.absent(),
    String? creadoEn,
  }) => VentasLocale(
    id: id ?? this.id,
    tipo: tipo ?? this.tipo,
    payload: payload ?? this.payload,
    estado: estado ?? this.estado,
    serie: serie.present ? serie.value : this.serie,
    correlativo: correlativo.present ? correlativo.value : this.correlativo,
    estadoSunat: estadoSunat.present ? estadoSunat.value : this.estadoSunat,
    fechaEmision: fechaEmision.present ? fechaEmision.value : this.fechaEmision,
    total: total.present ? total.value : this.total,
    creadoEn: creadoEn ?? this.creadoEn,
  );
  VentasLocale copyWithCompanion(VentasLocalesCompanion data) {
    return VentasLocale(
      id: data.id.present ? data.id.value : this.id,
      tipo: data.tipo.present ? data.tipo.value : this.tipo,
      payload: data.payload.present ? data.payload.value : this.payload,
      estado: data.estado.present ? data.estado.value : this.estado,
      serie: data.serie.present ? data.serie.value : this.serie,
      correlativo: data.correlativo.present
          ? data.correlativo.value
          : this.correlativo,
      estadoSunat: data.estadoSunat.present
          ? data.estadoSunat.value
          : this.estadoSunat,
      fechaEmision: data.fechaEmision.present
          ? data.fechaEmision.value
          : this.fechaEmision,
      total: data.total.present ? data.total.value : this.total,
      creadoEn: data.creadoEn.present ? data.creadoEn.value : this.creadoEn,
    );
  }

  @override
  String toString() {
    return (StringBuffer('VentasLocale(')
          ..write('id: $id, ')
          ..write('tipo: $tipo, ')
          ..write('payload: $payload, ')
          ..write('estado: $estado, ')
          ..write('serie: $serie, ')
          ..write('correlativo: $correlativo, ')
          ..write('estadoSunat: $estadoSunat, ')
          ..write('fechaEmision: $fechaEmision, ')
          ..write('total: $total, ')
          ..write('creadoEn: $creadoEn')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
    id,
    tipo,
    payload,
    estado,
    serie,
    correlativo,
    estadoSunat,
    fechaEmision,
    total,
    creadoEn,
  );
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is VentasLocale &&
          other.id == this.id &&
          other.tipo == this.tipo &&
          other.payload == this.payload &&
          other.estado == this.estado &&
          other.serie == this.serie &&
          other.correlativo == this.correlativo &&
          other.estadoSunat == this.estadoSunat &&
          other.fechaEmision == this.fechaEmision &&
          other.total == this.total &&
          other.creadoEn == this.creadoEn);
}

class VentasLocalesCompanion extends UpdateCompanion<VentasLocale> {
  final Value<String> id;
  final Value<String> tipo;
  final Value<String> payload;
  final Value<String> estado;
  final Value<String?> serie;
  final Value<int?> correlativo;
  final Value<String?> estadoSunat;
  final Value<String?> fechaEmision;
  final Value<String?> total;
  final Value<String> creadoEn;
  final Value<int> rowid;
  const VentasLocalesCompanion({
    this.id = const Value.absent(),
    this.tipo = const Value.absent(),
    this.payload = const Value.absent(),
    this.estado = const Value.absent(),
    this.serie = const Value.absent(),
    this.correlativo = const Value.absent(),
    this.estadoSunat = const Value.absent(),
    this.fechaEmision = const Value.absent(),
    this.total = const Value.absent(),
    this.creadoEn = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  VentasLocalesCompanion.insert({
    required String id,
    required String tipo,
    required String payload,
    this.estado = const Value.absent(),
    this.serie = const Value.absent(),
    this.correlativo = const Value.absent(),
    this.estadoSunat = const Value.absent(),
    this.fechaEmision = const Value.absent(),
    this.total = const Value.absent(),
    required String creadoEn,
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       tipo = Value(tipo),
       payload = Value(payload),
       creadoEn = Value(creadoEn);
  static Insertable<VentasLocale> custom({
    Expression<String>? id,
    Expression<String>? tipo,
    Expression<String>? payload,
    Expression<String>? estado,
    Expression<String>? serie,
    Expression<int>? correlativo,
    Expression<String>? estadoSunat,
    Expression<String>? fechaEmision,
    Expression<String>? total,
    Expression<String>? creadoEn,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (tipo != null) 'tipo': tipo,
      if (payload != null) 'payload': payload,
      if (estado != null) 'estado': estado,
      if (serie != null) 'serie': serie,
      if (correlativo != null) 'correlativo': correlativo,
      if (estadoSunat != null) 'estado_sunat': estadoSunat,
      if (fechaEmision != null) 'fecha_emision': fechaEmision,
      if (total != null) 'total': total,
      if (creadoEn != null) 'creado_en': creadoEn,
      if (rowid != null) 'rowid': rowid,
    });
  }

  VentasLocalesCompanion copyWith({
    Value<String>? id,
    Value<String>? tipo,
    Value<String>? payload,
    Value<String>? estado,
    Value<String?>? serie,
    Value<int?>? correlativo,
    Value<String?>? estadoSunat,
    Value<String?>? fechaEmision,
    Value<String?>? total,
    Value<String>? creadoEn,
    Value<int>? rowid,
  }) {
    return VentasLocalesCompanion(
      id: id ?? this.id,
      tipo: tipo ?? this.tipo,
      payload: payload ?? this.payload,
      estado: estado ?? this.estado,
      serie: serie ?? this.serie,
      correlativo: correlativo ?? this.correlativo,
      estadoSunat: estadoSunat ?? this.estadoSunat,
      fechaEmision: fechaEmision ?? this.fechaEmision,
      total: total ?? this.total,
      creadoEn: creadoEn ?? this.creadoEn,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (tipo.present) {
      map['tipo'] = Variable<String>(tipo.value);
    }
    if (payload.present) {
      map['payload'] = Variable<String>(payload.value);
    }
    if (estado.present) {
      map['estado'] = Variable<String>(estado.value);
    }
    if (serie.present) {
      map['serie'] = Variable<String>(serie.value);
    }
    if (correlativo.present) {
      map['correlativo'] = Variable<int>(correlativo.value);
    }
    if (estadoSunat.present) {
      map['estado_sunat'] = Variable<String>(estadoSunat.value);
    }
    if (fechaEmision.present) {
      map['fecha_emision'] = Variable<String>(fechaEmision.value);
    }
    if (total.present) {
      map['total'] = Variable<String>(total.value);
    }
    if (creadoEn.present) {
      map['creado_en'] = Variable<String>(creadoEn.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('VentasLocalesCompanion(')
          ..write('id: $id, ')
          ..write('tipo: $tipo, ')
          ..write('payload: $payload, ')
          ..write('estado: $estado, ')
          ..write('serie: $serie, ')
          ..write('correlativo: $correlativo, ')
          ..write('estadoSunat: $estadoSunat, ')
          ..write('fechaEmision: $fechaEmision, ')
          ..write('total: $total, ')
          ..write('creadoEn: $creadoEn, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $ColaSincronizacionTable extends ColaSincronizacion
    with TableInfo<$ColaSincronizacionTable, ColaSincronizacionData> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $ColaSincronizacionTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _ventaIdMeta = const VerificationMeta(
    'ventaId',
  );
  @override
  late final GeneratedColumn<String> ventaId = GeneratedColumn<String>(
    'venta_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _payloadMeta = const VerificationMeta(
    'payload',
  );
  @override
  late final GeneratedColumn<String> payload = GeneratedColumn<String>(
    'payload',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _intentosMeta = const VerificationMeta(
    'intentos',
  );
  @override
  late final GeneratedColumn<int> intentos = GeneratedColumn<int>(
    'intentos',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
    defaultValue: const Constant(0),
  );
  static const VerificationMeta _ultimoIntentoMeta = const VerificationMeta(
    'ultimoIntento',
  );
  @override
  late final GeneratedColumn<String> ultimoIntento = GeneratedColumn<String>(
    'ultimo_intento',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _estadoMeta = const VerificationMeta('estado');
  @override
  late final GeneratedColumn<String> estado = GeneratedColumn<String>(
    'estado',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
    defaultValue: const Constant('PENDIENTE'),
  );
  @override
  List<GeneratedColumn> get $columns => [
    id,
    ventaId,
    payload,
    intentos,
    ultimoIntento,
    estado,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'cola_sincronizacion';
  @override
  VerificationContext validateIntegrity(
    Insertable<ColaSincronizacionData> instance, {
    bool isInserting = false,
  }) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('venta_id')) {
      context.handle(
        _ventaIdMeta,
        ventaId.isAcceptableOrUnknown(data['venta_id']!, _ventaIdMeta),
      );
    } else if (isInserting) {
      context.missing(_ventaIdMeta);
    }
    if (data.containsKey('payload')) {
      context.handle(
        _payloadMeta,
        payload.isAcceptableOrUnknown(data['payload']!, _payloadMeta),
      );
    } else if (isInserting) {
      context.missing(_payloadMeta);
    }
    if (data.containsKey('intentos')) {
      context.handle(
        _intentosMeta,
        intentos.isAcceptableOrUnknown(data['intentos']!, _intentosMeta),
      );
    }
    if (data.containsKey('ultimo_intento')) {
      context.handle(
        _ultimoIntentoMeta,
        ultimoIntento.isAcceptableOrUnknown(
          data['ultimo_intento']!,
          _ultimoIntentoMeta,
        ),
      );
    }
    if (data.containsKey('estado')) {
      context.handle(
        _estadoMeta,
        estado.isAcceptableOrUnknown(data['estado']!, _estadoMeta),
      );
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  ColaSincronizacionData map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return ColaSincronizacionData(
      id: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}id'],
      )!,
      ventaId: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}venta_id'],
      )!,
      payload: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}payload'],
      )!,
      intentos: attachedDatabase.typeMapping.read(
        DriftSqlType.int,
        data['${effectivePrefix}intentos'],
      )!,
      ultimoIntento: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}ultimo_intento'],
      ),
      estado: attachedDatabase.typeMapping.read(
        DriftSqlType.string,
        data['${effectivePrefix}estado'],
      )!,
    );
  }

  @override
  $ColaSincronizacionTable createAlias(String alias) {
    return $ColaSincronizacionTable(attachedDatabase, alias);
  }
}

class ColaSincronizacionData extends DataClass
    implements Insertable<ColaSincronizacionData> {
  final String id;
  final String ventaId;
  final String payload;
  final int intentos;
  final String? ultimoIntento;
  final String estado;
  const ColaSincronizacionData({
    required this.id,
    required this.ventaId,
    required this.payload,
    required this.intentos,
    this.ultimoIntento,
    required this.estado,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['venta_id'] = Variable<String>(ventaId);
    map['payload'] = Variable<String>(payload);
    map['intentos'] = Variable<int>(intentos);
    if (!nullToAbsent || ultimoIntento != null) {
      map['ultimo_intento'] = Variable<String>(ultimoIntento);
    }
    map['estado'] = Variable<String>(estado);
    return map;
  }

  ColaSincronizacionCompanion toCompanion(bool nullToAbsent) {
    return ColaSincronizacionCompanion(
      id: Value(id),
      ventaId: Value(ventaId),
      payload: Value(payload),
      intentos: Value(intentos),
      ultimoIntento: ultimoIntento == null && nullToAbsent
          ? const Value.absent()
          : Value(ultimoIntento),
      estado: Value(estado),
    );
  }

  factory ColaSincronizacionData.fromJson(
    Map<String, dynamic> json, {
    ValueSerializer? serializer,
  }) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return ColaSincronizacionData(
      id: serializer.fromJson<String>(json['id']),
      ventaId: serializer.fromJson<String>(json['ventaId']),
      payload: serializer.fromJson<String>(json['payload']),
      intentos: serializer.fromJson<int>(json['intentos']),
      ultimoIntento: serializer.fromJson<String?>(json['ultimoIntento']),
      estado: serializer.fromJson<String>(json['estado']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'ventaId': serializer.toJson<String>(ventaId),
      'payload': serializer.toJson<String>(payload),
      'intentos': serializer.toJson<int>(intentos),
      'ultimoIntento': serializer.toJson<String?>(ultimoIntento),
      'estado': serializer.toJson<String>(estado),
    };
  }

  ColaSincronizacionData copyWith({
    String? id,
    String? ventaId,
    String? payload,
    int? intentos,
    Value<String?> ultimoIntento = const Value.absent(),
    String? estado,
  }) => ColaSincronizacionData(
    id: id ?? this.id,
    ventaId: ventaId ?? this.ventaId,
    payload: payload ?? this.payload,
    intentos: intentos ?? this.intentos,
    ultimoIntento: ultimoIntento.present
        ? ultimoIntento.value
        : this.ultimoIntento,
    estado: estado ?? this.estado,
  );
  ColaSincronizacionData copyWithCompanion(ColaSincronizacionCompanion data) {
    return ColaSincronizacionData(
      id: data.id.present ? data.id.value : this.id,
      ventaId: data.ventaId.present ? data.ventaId.value : this.ventaId,
      payload: data.payload.present ? data.payload.value : this.payload,
      intentos: data.intentos.present ? data.intentos.value : this.intentos,
      ultimoIntento: data.ultimoIntento.present
          ? data.ultimoIntento.value
          : this.ultimoIntento,
      estado: data.estado.present ? data.estado.value : this.estado,
    );
  }

  @override
  String toString() {
    return (StringBuffer('ColaSincronizacionData(')
          ..write('id: $id, ')
          ..write('ventaId: $ventaId, ')
          ..write('payload: $payload, ')
          ..write('intentos: $intentos, ')
          ..write('ultimoIntento: $ultimoIntento, ')
          ..write('estado: $estado')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode =>
      Object.hash(id, ventaId, payload, intentos, ultimoIntento, estado);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is ColaSincronizacionData &&
          other.id == this.id &&
          other.ventaId == this.ventaId &&
          other.payload == this.payload &&
          other.intentos == this.intentos &&
          other.ultimoIntento == this.ultimoIntento &&
          other.estado == this.estado);
}

class ColaSincronizacionCompanion
    extends UpdateCompanion<ColaSincronizacionData> {
  final Value<String> id;
  final Value<String> ventaId;
  final Value<String> payload;
  final Value<int> intentos;
  final Value<String?> ultimoIntento;
  final Value<String> estado;
  final Value<int> rowid;
  const ColaSincronizacionCompanion({
    this.id = const Value.absent(),
    this.ventaId = const Value.absent(),
    this.payload = const Value.absent(),
    this.intentos = const Value.absent(),
    this.ultimoIntento = const Value.absent(),
    this.estado = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  ColaSincronizacionCompanion.insert({
    required String id,
    required String ventaId,
    required String payload,
    this.intentos = const Value.absent(),
    this.ultimoIntento = const Value.absent(),
    this.estado = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : id = Value(id),
       ventaId = Value(ventaId),
       payload = Value(payload);
  static Insertable<ColaSincronizacionData> custom({
    Expression<String>? id,
    Expression<String>? ventaId,
    Expression<String>? payload,
    Expression<int>? intentos,
    Expression<String>? ultimoIntento,
    Expression<String>? estado,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (ventaId != null) 'venta_id': ventaId,
      if (payload != null) 'payload': payload,
      if (intentos != null) 'intentos': intentos,
      if (ultimoIntento != null) 'ultimo_intento': ultimoIntento,
      if (estado != null) 'estado': estado,
      if (rowid != null) 'rowid': rowid,
    });
  }

  ColaSincronizacionCompanion copyWith({
    Value<String>? id,
    Value<String>? ventaId,
    Value<String>? payload,
    Value<int>? intentos,
    Value<String?>? ultimoIntento,
    Value<String>? estado,
    Value<int>? rowid,
  }) {
    return ColaSincronizacionCompanion(
      id: id ?? this.id,
      ventaId: ventaId ?? this.ventaId,
      payload: payload ?? this.payload,
      intentos: intentos ?? this.intentos,
      ultimoIntento: ultimoIntento ?? this.ultimoIntento,
      estado: estado ?? this.estado,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (ventaId.present) {
      map['venta_id'] = Variable<String>(ventaId.value);
    }
    if (payload.present) {
      map['payload'] = Variable<String>(payload.value);
    }
    if (intentos.present) {
      map['intentos'] = Variable<int>(intentos.value);
    }
    if (ultimoIntento.present) {
      map['ultimo_intento'] = Variable<String>(ultimoIntento.value);
    }
    if (estado.present) {
      map['estado'] = Variable<String>(estado.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('ColaSincronizacionCompanion(')
          ..write('id: $id, ')
          ..write('ventaId: $ventaId, ')
          ..write('payload: $payload, ')
          ..write('intentos: $intentos, ')
          ..write('ultimoIntento: $ultimoIntento, ')
          ..write('estado: $estado, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

abstract class _$AppDatabase extends GeneratedDatabase {
  _$AppDatabase(QueryExecutor e) : super(e);
  $AppDatabaseManager get managers => $AppDatabaseManager(this);
  late final $VentasLocalesTable ventasLocales = $VentasLocalesTable(this);
  late final $ColaSincronizacionTable colaSincronizacion =
      $ColaSincronizacionTable(this);
  @override
  Iterable<TableInfo<Table, Object?>> get allTables =>
      allSchemaEntities.whereType<TableInfo<Table, Object?>>();
  @override
  List<DatabaseSchemaEntity> get allSchemaEntities => [
    ventasLocales,
    colaSincronizacion,
  ];
}

typedef $$VentasLocalesTableCreateCompanionBuilder =
    VentasLocalesCompanion Function({
      required String id,
      required String tipo,
      required String payload,
      Value<String> estado,
      Value<String?> serie,
      Value<int?> correlativo,
      Value<String?> estadoSunat,
      Value<String?> fechaEmision,
      Value<String?> total,
      required String creadoEn,
      Value<int> rowid,
    });
typedef $$VentasLocalesTableUpdateCompanionBuilder =
    VentasLocalesCompanion Function({
      Value<String> id,
      Value<String> tipo,
      Value<String> payload,
      Value<String> estado,
      Value<String?> serie,
      Value<int?> correlativo,
      Value<String?> estadoSunat,
      Value<String?> fechaEmision,
      Value<String?> total,
      Value<String> creadoEn,
      Value<int> rowid,
    });

class $$VentasLocalesTableFilterComposer
    extends Composer<_$AppDatabase, $VentasLocalesTable> {
  $$VentasLocalesTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get tipo => $composableBuilder(
    column: $table.tipo,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get payload => $composableBuilder(
    column: $table.payload,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get estado => $composableBuilder(
    column: $table.estado,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get serie => $composableBuilder(
    column: $table.serie,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get correlativo => $composableBuilder(
    column: $table.correlativo,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get estadoSunat => $composableBuilder(
    column: $table.estadoSunat,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get fechaEmision => $composableBuilder(
    column: $table.fechaEmision,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get total => $composableBuilder(
    column: $table.total,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get creadoEn => $composableBuilder(
    column: $table.creadoEn,
    builder: (column) => ColumnFilters(column),
  );
}

class $$VentasLocalesTableOrderingComposer
    extends Composer<_$AppDatabase, $VentasLocalesTable> {
  $$VentasLocalesTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get tipo => $composableBuilder(
    column: $table.tipo,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get payload => $composableBuilder(
    column: $table.payload,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get estado => $composableBuilder(
    column: $table.estado,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get serie => $composableBuilder(
    column: $table.serie,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get correlativo => $composableBuilder(
    column: $table.correlativo,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get estadoSunat => $composableBuilder(
    column: $table.estadoSunat,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get fechaEmision => $composableBuilder(
    column: $table.fechaEmision,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get total => $composableBuilder(
    column: $table.total,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get creadoEn => $composableBuilder(
    column: $table.creadoEn,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$VentasLocalesTableAnnotationComposer
    extends Composer<_$AppDatabase, $VentasLocalesTable> {
  $$VentasLocalesTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get tipo =>
      $composableBuilder(column: $table.tipo, builder: (column) => column);

  GeneratedColumn<String> get payload =>
      $composableBuilder(column: $table.payload, builder: (column) => column);

  GeneratedColumn<String> get estado =>
      $composableBuilder(column: $table.estado, builder: (column) => column);

  GeneratedColumn<String> get serie =>
      $composableBuilder(column: $table.serie, builder: (column) => column);

  GeneratedColumn<int> get correlativo => $composableBuilder(
    column: $table.correlativo,
    builder: (column) => column,
  );

  GeneratedColumn<String> get estadoSunat => $composableBuilder(
    column: $table.estadoSunat,
    builder: (column) => column,
  );

  GeneratedColumn<String> get fechaEmision => $composableBuilder(
    column: $table.fechaEmision,
    builder: (column) => column,
  );

  GeneratedColumn<String> get total =>
      $composableBuilder(column: $table.total, builder: (column) => column);

  GeneratedColumn<String> get creadoEn =>
      $composableBuilder(column: $table.creadoEn, builder: (column) => column);
}

class $$VentasLocalesTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $VentasLocalesTable,
          VentasLocale,
          $$VentasLocalesTableFilterComposer,
          $$VentasLocalesTableOrderingComposer,
          $$VentasLocalesTableAnnotationComposer,
          $$VentasLocalesTableCreateCompanionBuilder,
          $$VentasLocalesTableUpdateCompanionBuilder,
          (
            VentasLocale,
            BaseReferences<_$AppDatabase, $VentasLocalesTable, VentasLocale>,
          ),
          VentasLocale,
          PrefetchHooks Function()
        > {
  $$VentasLocalesTableTableManager(_$AppDatabase db, $VentasLocalesTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$VentasLocalesTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$VentasLocalesTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$VentasLocalesTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> tipo = const Value.absent(),
                Value<String> payload = const Value.absent(),
                Value<String> estado = const Value.absent(),
                Value<String?> serie = const Value.absent(),
                Value<int?> correlativo = const Value.absent(),
                Value<String?> estadoSunat = const Value.absent(),
                Value<String?> fechaEmision = const Value.absent(),
                Value<String?> total = const Value.absent(),
                Value<String> creadoEn = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => VentasLocalesCompanion(
                id: id,
                tipo: tipo,
                payload: payload,
                estado: estado,
                serie: serie,
                correlativo: correlativo,
                estadoSunat: estadoSunat,
                fechaEmision: fechaEmision,
                total: total,
                creadoEn: creadoEn,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String tipo,
                required String payload,
                Value<String> estado = const Value.absent(),
                Value<String?> serie = const Value.absent(),
                Value<int?> correlativo = const Value.absent(),
                Value<String?> estadoSunat = const Value.absent(),
                Value<String?> fechaEmision = const Value.absent(),
                Value<String?> total = const Value.absent(),
                required String creadoEn,
                Value<int> rowid = const Value.absent(),
              }) => VentasLocalesCompanion.insert(
                id: id,
                tipo: tipo,
                payload: payload,
                estado: estado,
                serie: serie,
                correlativo: correlativo,
                estadoSunat: estadoSunat,
                fechaEmision: fechaEmision,
                total: total,
                creadoEn: creadoEn,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$VentasLocalesTable, VentasLocale>(table),
                  BaseReferences<
                    _$AppDatabase,
                    $VentasLocalesTable,
                    VentasLocale
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$VentasLocalesTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $VentasLocalesTable,
      VentasLocale,
      $$VentasLocalesTableFilterComposer,
      $$VentasLocalesTableOrderingComposer,
      $$VentasLocalesTableAnnotationComposer,
      $$VentasLocalesTableCreateCompanionBuilder,
      $$VentasLocalesTableUpdateCompanionBuilder,
      (
        VentasLocale,
        BaseReferences<_$AppDatabase, $VentasLocalesTable, VentasLocale>,
      ),
      VentasLocale,
      PrefetchHooks Function()
    >;
typedef $$ColaSincronizacionTableCreateCompanionBuilder =
    ColaSincronizacionCompanion Function({
      required String id,
      required String ventaId,
      required String payload,
      Value<int> intentos,
      Value<String?> ultimoIntento,
      Value<String> estado,
      Value<int> rowid,
    });
typedef $$ColaSincronizacionTableUpdateCompanionBuilder =
    ColaSincronizacionCompanion Function({
      Value<String> id,
      Value<String> ventaId,
      Value<String> payload,
      Value<int> intentos,
      Value<String?> ultimoIntento,
      Value<String> estado,
      Value<int> rowid,
    });

class $$ColaSincronizacionTableFilterComposer
    extends Composer<_$AppDatabase, $ColaSincronizacionTable> {
  $$ColaSincronizacionTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get ventaId => $composableBuilder(
    column: $table.ventaId,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get payload => $composableBuilder(
    column: $table.payload,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<int> get intentos => $composableBuilder(
    column: $table.intentos,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get ultimoIntento => $composableBuilder(
    column: $table.ultimoIntento,
    builder: (column) => ColumnFilters(column),
  );

  ColumnFilters<String> get estado => $composableBuilder(
    column: $table.estado,
    builder: (column) => ColumnFilters(column),
  );
}

class $$ColaSincronizacionTableOrderingComposer
    extends Composer<_$AppDatabase, $ColaSincronizacionTable> {
  $$ColaSincronizacionTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
    column: $table.id,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get ventaId => $composableBuilder(
    column: $table.ventaId,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get payload => $composableBuilder(
    column: $table.payload,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<int> get intentos => $composableBuilder(
    column: $table.intentos,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get ultimoIntento => $composableBuilder(
    column: $table.ultimoIntento,
    builder: (column) => ColumnOrderings(column),
  );

  ColumnOrderings<String> get estado => $composableBuilder(
    column: $table.estado,
    builder: (column) => ColumnOrderings(column),
  );
}

class $$ColaSincronizacionTableAnnotationComposer
    extends Composer<_$AppDatabase, $ColaSincronizacionTable> {
  $$ColaSincronizacionTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get ventaId =>
      $composableBuilder(column: $table.ventaId, builder: (column) => column);

  GeneratedColumn<String> get payload =>
      $composableBuilder(column: $table.payload, builder: (column) => column);

  GeneratedColumn<int> get intentos =>
      $composableBuilder(column: $table.intentos, builder: (column) => column);

  GeneratedColumn<String> get ultimoIntento => $composableBuilder(
    column: $table.ultimoIntento,
    builder: (column) => column,
  );

  GeneratedColumn<String> get estado =>
      $composableBuilder(column: $table.estado, builder: (column) => column);
}

class $$ColaSincronizacionTableTableManager
    extends
        RootTableManager<
          _$AppDatabase,
          $ColaSincronizacionTable,
          ColaSincronizacionData,
          $$ColaSincronizacionTableFilterComposer,
          $$ColaSincronizacionTableOrderingComposer,
          $$ColaSincronizacionTableAnnotationComposer,
          $$ColaSincronizacionTableCreateCompanionBuilder,
          $$ColaSincronizacionTableUpdateCompanionBuilder,
          (
            ColaSincronizacionData,
            BaseReferences<
              _$AppDatabase,
              $ColaSincronizacionTable,
              ColaSincronizacionData
            >,
          ),
          ColaSincronizacionData,
          PrefetchHooks Function()
        > {
  $$ColaSincronizacionTableTableManager(
    _$AppDatabase db,
    $ColaSincronizacionTable table,
  ) : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$ColaSincronizacionTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$ColaSincronizacionTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$ColaSincronizacionTableAnnotationComposer(
                $db: db,
                $table: table,
              ),
          updateCompanionCallback:
              ({
                Value<String> id = const Value.absent(),
                Value<String> ventaId = const Value.absent(),
                Value<String> payload = const Value.absent(),
                Value<int> intentos = const Value.absent(),
                Value<String?> ultimoIntento = const Value.absent(),
                Value<String> estado = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => ColaSincronizacionCompanion(
                id: id,
                ventaId: ventaId,
                payload: payload,
                intentos: intentos,
                ultimoIntento: ultimoIntento,
                estado: estado,
                rowid: rowid,
              ),
          createCompanionCallback:
              ({
                required String id,
                required String ventaId,
                required String payload,
                Value<int> intentos = const Value.absent(),
                Value<String?> ultimoIntento = const Value.absent(),
                Value<String> estado = const Value.absent(),
                Value<int> rowid = const Value.absent(),
              }) => ColaSincronizacionCompanion.insert(
                id: id,
                ventaId: ventaId,
                payload: payload,
                intentos: intentos,
                ultimoIntento: ultimoIntento,
                estado: estado,
                rowid: rowid,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$ColaSincronizacionTable, ColaSincronizacionData>(
                    table,
                  ),
                  BaseReferences<
                    _$AppDatabase,
                    $ColaSincronizacionTable,
                    ColaSincronizacionData
                  >(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$ColaSincronizacionTableProcessedTableManager =
    ProcessedTableManager<
      _$AppDatabase,
      $ColaSincronizacionTable,
      ColaSincronizacionData,
      $$ColaSincronizacionTableFilterComposer,
      $$ColaSincronizacionTableOrderingComposer,
      $$ColaSincronizacionTableAnnotationComposer,
      $$ColaSincronizacionTableCreateCompanionBuilder,
      $$ColaSincronizacionTableUpdateCompanionBuilder,
      (
        ColaSincronizacionData,
        BaseReferences<
          _$AppDatabase,
          $ColaSincronizacionTable,
          ColaSincronizacionData
        >,
      ),
      ColaSincronizacionData,
      PrefetchHooks Function()
    >;

class $AppDatabaseManager {
  final _$AppDatabase _db;
  $AppDatabaseManager(this._db);
  $$VentasLocalesTableTableManager get ventasLocales =>
      $$VentasLocalesTableTableManager(_db, _db.ventasLocales);
  $$ColaSincronizacionTableTableManager get colaSincronizacion =>
      $$ColaSincronizacionTableTableManager(_db, _db.colaSincronizacion);
}
