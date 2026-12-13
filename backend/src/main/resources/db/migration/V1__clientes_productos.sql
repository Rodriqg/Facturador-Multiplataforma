CREATE TABLE cliente (
    id UUID PRIMARY KEY,
    tipo_documento VARCHAR(20) NOT NULL,
    numero_documento VARCHAR(12),
    nombre VARCHAR(200) NOT NULL,
    direccion VARCHAR(250),
    frecuente BOOLEAN NOT NULL DEFAULT FALSE,
    telefono VARCHAR(15),
    correo VARCHAR(100),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL,
    actualizado_en TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uq_cliente_documento
    ON cliente (tipo_documento, numero_documento)
    WHERE tipo_documento <> 'SIN_DOCUMENTO' AND numero_documento IS NOT NULL;

CREATE INDEX ix_cliente_actualizado ON cliente (actualizado_en);

CREATE TABLE producto (
    id UUID PRIMARY KEY,
    codigo VARCHAR(30),
    nombre VARCHAR(150) NOT NULL,
    tipo_precio VARCHAR(20) NOT NULL,
    precio_con_igv NUMERIC(12, 2) NOT NULL,
    unidad_sunat VARCHAR(20) NOT NULL DEFAULT 'UNIDAD',
    afectacion_igv VARCHAR(20) NOT NULL DEFAULT 'GRAVADO',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL,
    actualizado_en TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uq_producto_codigo
    ON producto (codigo)
    WHERE codigo IS NOT NULL;

CREATE INDEX ix_producto_actualizado ON producto (actualizado_en);

CREATE TABLE producto_precio_historial (
    id BIGSERIAL PRIMARY KEY,
    producto_id UUID NOT NULL REFERENCES producto (id),
    precio_con_igv NUMERIC(12, 2) NOT NULL,
    vigente_desde TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_historial_producto_fecha
    ON producto_precio_historial (producto_id, vigente_desde);
