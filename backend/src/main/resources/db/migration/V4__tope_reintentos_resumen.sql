ALTER TABLE resumen_diario DROP CONSTRAINT resumen_diario_estado_check;
ALTER TABLE resumen_diario ADD CONSTRAINT resumen_diario_estado_check
    CHECK (estado IN ('POR_ENVIAR','ENVIADO','CONSULTANDO','ACEPTADA','RECHAZADA','REQUIERE_ATENCION'));

CREATE INDEX ix_resumen_requiere_atencion ON resumen_diario(actualizado_en)
    WHERE estado = 'REQUIERE_ATENCION';
