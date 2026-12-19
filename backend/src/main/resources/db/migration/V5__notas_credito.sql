-- E23: notas de credito. Contrato modelo-datos.md v0.4.0, seccion "Notas de credito".
--
-- Una nota vive en la tabla venta y no en una aparte: comparte items, numeracion,
-- cola de envio y maquina de estados con boletas y facturas.

ALTER TABLE serie DROP CONSTRAINT ck_serie_tipo;
ALTER TABLE serie ADD CONSTRAINT ck_serie_tipo
    CHECK (tipo_comprobante IN ('BOLETA','FACTURA','NOTA_CREDITO_BOLETA','NOTA_CREDITO_FACTURA'));

-- La serie de una nota empieza en F o en B segun el documento QUE MODIFICA, no segun
-- lo que la nota es (Anexo N.3 de la RS 114-2019). Las dos van con tipo SUNAT 07.
INSERT INTO serie (id, tipo_comprobante, serie, ultimo_correlativo) VALUES
 ('00000000-0000-4000-8000-000000000004', 'NOTA_CREDITO_BOLETA', 'BN01', 0),
 ('00000000-0000-4000-8000-000000000005', 'NOTA_CREDITO_FACTURA', 'FN01', 0);

ALTER TABLE venta
    ADD COLUMN documento_modificado_id UUID REFERENCES venta(id),
    ADD COLUMN motivo_codigo VARCHAR(2),
    ADD COLUMN motivo_descripcion VARCHAR(250);

-- Los tres campos son obligatorios en los dos tipos NOTA_CREDITO_* y prohibidos en el
-- resto. En la base y no solo en Java: una fila mal escrita por un script, una
-- migracion futura o una restauracion no tiene que poder existir.
ALTER TABLE venta ADD CONSTRAINT ck_venta_nota_credito CHECK (
    (tipo IN ('NOTA_CREDITO_BOLETA','NOTA_CREDITO_FACTURA')
        AND documento_modificado_id IS NOT NULL
        AND motivo_codigo IS NOT NULL
        AND motivo_descripcion IS NOT NULL
        AND length(btrim(motivo_descripcion)) > 0)
    OR
    (tipo NOT IN ('NOTA_CREDITO_BOLETA','NOTA_CREDITO_FACTURA')
        AND documento_modificado_id IS NULL
        AND motivo_codigo IS NULL
        AND motivo_descripcion IS NULL)
);

-- Solo los seis motivos del catalogo 09 que aplican a la tienda. El catalogo llega a 13;
-- el resto no se implementa, y una nota con un codigo fuera de estos no debe guardarse.
ALTER TABLE venta ADD CONSTRAINT ck_venta_motivo_catalogo09
    CHECK (motivo_codigo IS NULL OR motivo_codigo IN ('01','02','03','06','07','09'));

-- Una nota no puede modificarse a si misma.
ALTER TABLE venta ADD CONSTRAINT ck_venta_nota_no_autorreferente
    CHECK (documento_modificado_id IS NULL OR documento_modificado_id <> id);

-- El worker de emision individual busca por (tipo, estado); con las notas adentro el
-- indice parcial de boletas ya no alcanza.
CREATE INDEX ix_venta_individual_pendiente ON venta(fecha_emision, correlativo)
    WHERE estado = 'NUMERADA' AND tipo IN ('FACTURA','NOTA_CREDITO_BOLETA','NOTA_CREDITO_FACTURA');

CREATE INDEX ix_venta_documento_modificado ON venta(documento_modificado_id)
    WHERE documento_modificado_id IS NOT NULL;
