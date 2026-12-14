CREATE TABLE emision_documento (
    venta_id UUID PRIMARY KEY REFERENCES venta(id),
    nombre_archivo VARCHAR(120) NOT NULL,
    xml_firmado BYTEA NOT NULL,
    cdr BYTEA,
    respuesta_codigo VARCHAR(20),
    respuesta_mensaje TEXT,
    hash VARCHAR(128),
    estado VARCHAR(20) NOT NULL DEFAULT 'POR_ENVIAR' CHECK (estado IN ('POR_ENVIAR','CONSULTANDO','ACEPTADA','RECHAZADA')),
    intentos INTEGER NOT NULL DEFAULT 0,
    enviado_en TIMESTAMPTZ,
    siguiente_intento TIMESTAMPTZ,
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE resumen_diario (
    id UUID PRIMARY KEY,
    fecha_emision DATE NOT NULL,
    correlativo INTEGER NOT NULL,
    estado VARCHAR(20) NOT NULL CHECK (estado IN ('POR_ENVIAR','ENVIADO','CONSULTANDO','ACEPTADA','RECHAZADA')),
    ticket VARCHAR(100),
    nombre_archivo VARCHAR(120) NOT NULL,
    xml_firmado BYTEA NOT NULL,
    cdr BYTEA,
    respuesta_codigo VARCHAR(20),
    respuesta_mensaje TEXT,
    enviado_en TIMESTAMPTZ,
    siguiente_consulta TIMESTAMPTZ,
    intentos INTEGER NOT NULL DEFAULT 0,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (fecha_emision, correlativo)
);

CREATE TABLE resumen_diario_venta (
    resumen_id UUID NOT NULL REFERENCES resumen_diario(id),
    venta_id UUID NOT NULL REFERENCES venta(id),
    PRIMARY KEY (resumen_id, venta_id),
    UNIQUE (venta_id)
);

CREATE INDEX ix_resumen_consulta ON resumen_diario(estado, siguiente_consulta);
CREATE INDEX ix_emision_documento_pendiente ON emision_documento(estado, siguiente_intento);
CREATE INDEX ix_venta_boleta_pendiente_resumen ON venta(fecha_emision, estado) WHERE tipo = 'BOLETA';
