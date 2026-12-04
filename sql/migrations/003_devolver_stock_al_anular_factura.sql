-- Agrega el trigger que devuelve el stock al anular una factura a una base de datos existente.
-- Es idempotente: se puede ejecutar más de una vez sin efectos adicionales.
-- Ejecutar una vez en cada despliegue existente (las instalaciones nuevas ya lo traen en init.sql).
-- Nota: no corrige el stock de las facturas que ya estaban anuladas antes de ejecutarla.

-- pos.restore_inventory_on_annul_invoice
-- Devuelve al inventario la cantidad vendida cuando una factura se anula (annulled pasa de false a true).
-- Solo actúa en esa transición, así que anular dos veces la misma factura no suma el stock dos veces.
-- Los servicios no tienen inventario, por lo que el UPDATE no les afecta.

CREATE OR REPLACE FUNCTION pos.restore_inventory_on_annul_invoice()
 RETURNS trigger
 LANGUAGE plpgsql
AS $function$
BEGIN
    UPDATE pos.inventories inv
    SET stock = inv.stock + sold.quantity
    FROM (
        SELECT item, SUM(amount) AS quantity
        FROM pos.invoice_details
        WHERE invoice = NEW.invoice_id
        GROUP BY item
    ) sold
    WHERE inv.item = sold.item;
    RETURN NEW;
END;
$function$
;

DROP TRIGGER IF EXISTS trg_restore_inventory_on_annul_invoice ON pos.invoices;

CREATE TRIGGER trg_restore_inventory_on_annul_invoice
AFTER UPDATE OF annulled ON pos.invoices
FOR EACH ROW
WHEN (COALESCE(OLD.annulled, false) = false AND NEW.annulled = true)
EXECUTE FUNCTION pos.restore_inventory_on_annul_invoice();
