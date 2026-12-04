-- Agrega el método de pago "Canje" a una base de datos existente.
-- Es idempotente: se puede ejecutar más de una vez sin efectos adicionales.
-- Ejecutar una vez en cada despliegue existente (las instalaciones nuevas ya lo traen en init.sql).

ALTER TABLE pos.payment_methods
    ADD COLUMN IF NOT EXISTS exchange BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE pos.invoices
    ADD COLUMN IF NOT EXISTS concept VARCHAR(500) NULL;

-- 'CJ' es un código interno (no corresponde a un código de Hacienda).
INSERT INTO pos.payment_methods (code, description, visible, exchange)
VALUES ('CJ', 'Canje', true, true)
ON CONFLICT (code) DO UPDATE SET exchange = true, visible = true;
