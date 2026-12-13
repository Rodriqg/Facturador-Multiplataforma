CREATE TABLE serie (
    id UUID PRIMARY KEY,
    tipo_comprobante VARCHAR(20) NOT NULL,
    serie VARCHAR(4) NOT NULL UNIQUE,
    ultimo_correlativo INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT ck_serie_tipo CHECK (tipo_comprobante IN ('BOLETA', 'FACTURA'))
);
INSERT INTO serie (id, tipo_comprobante, serie, ultimo_correlativo) VALUES
 ('00000000-0000-4000-8000-000000000003', 'BOLETA', 'B001', 0),
 ('00000000-0000-4000-8000-000000000001', 'FACTURA', 'F001', 0);

CREATE TABLE usuario (
 id UUID PRIMARY KEY, nombre VARCHAR(200) NOT NULL, usuario VARCHAR(100) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL, rol VARCHAR(20) NOT NULL, activo BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE venta (
 id UUID PRIMARY KEY, tipo VARCHAR(20) NOT NULL, estado VARCHAR(20) NOT NULL,
 serie VARCHAR(4), correlativo INTEGER, cliente_id UUID NOT NULL REFERENCES cliente(id),
 fecha_emision DATE, forma_pago VARCHAR(20) NOT NULL, usar_direccion VARCHAR(20),
 op_gravada NUMERIC(14,2) NOT NULL, igv NUMERIC(14,2) NOT NULL, total NUMERIC(14,2) NOT NULL,
 observacion VARCHAR(250), origen_cotizacion_id UUID, contenido_hash VARCHAR(64) NOT NULL, creado_en TIMESTAMPTZ NOT NULL,
 actualizado_en TIMESTAMPTZ NOT NULL,
 CONSTRAINT uq_venta_correlativo UNIQUE (serie, correlativo),
 CONSTRAINT ck_venta_numero_estado CHECK ((tipo = 'COTIZACION' AND serie = 'C001' AND correlativo IS NULL) OR (tipo <> 'COTIZACION' AND ((estado = 'PENDIENTE' AND serie IS NULL AND correlativo IS NULL) OR (estado <> 'PENDIENTE' AND serie IS NOT NULL AND correlativo IS NOT NULL))))
);
CREATE TABLE venta_item (
 id BIGSERIAL PRIMARY KEY, venta_id UUID NOT NULL REFERENCES venta(id), producto_id UUID,
 descripcion VARCHAR(250) NOT NULL, unidad_sunat VARCHAR(20) NOT NULL, ancho_cm NUMERIC(12,2), alto_cm NUMERIC(12,2),
 cantidad NUMERIC(14,4) NOT NULL, modo_precio VARCHAR(20) NOT NULL,
 precio_unitario_con_igv NUMERIC(18,6) NOT NULL, valor_unitario NUMERIC(20,10) NOT NULL,
 importe_con_igv NUMERIC(14,2) NOT NULL, valor_venta NUMERIC(14,2) NOT NULL, igv NUMERIC(14,2) NOT NULL
);
CREATE TABLE cuota (
 id BIGSERIAL PRIMARY KEY, venta_id UUID NOT NULL REFERENCES venta(id), numero INTEGER NOT NULL,
 monto NUMERIC(14,2) NOT NULL, fecha_vencimiento DATE NOT NULL, pagada_en TIMESTAMPTZ,
 UNIQUE (venta_id, numero)
);
CREATE INDEX ix_venta_creado ON venta(creado_en DESC);
