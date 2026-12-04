-- Agrega a los usuarios la fecha del último cambio de contraseña en una base de datos existente.
-- Es idempotente: se puede ejecutar más de una vez sin efectos adicionales.
-- Ejecutar una vez en cada despliegue existente (las instalaciones nuevas ya lo traen en init.sql).
--
-- Los tokens emitidos antes de esa fecha dejan de ser válidos, así que cambiar la contraseña cierra
-- las sesiones abiertas en otros dispositivos. Los usuarios existentes quedan en NULL (nunca la cambiaron)
-- y sus sesiones actuales siguen funcionando.

ALTER TABLE pos.users ADD COLUMN IF NOT EXISTS password_changed_at timestamp(6) with time zone NULL;
