-- Creación del schema respectivo.
CREATE SCHEMA IF NOT EXISTS pos;

-- pos.users definition

-- Drop table

-- DROP TABLE pos.users;

CREATE TABLE pos.users (
	user_id varchar(255) NOT NULL,
	created_at timestamp(6) NOT NULL,
	updated_at timestamp(6) NULL,
	active bool NULL,
	complete_name varchar(255) NULL,
	"password" varchar(255) NULL,
	user_role varchar(255) NULL,
	username varchar(255) NULL,
	created_by varchar(255) NULL,
	updated_by varchar(255) NULL,
	password_changed_at timestamp(6) with time zone NULL,
	CONSTRAINT ukr43af9ap4edm43mmtq01oddj6 UNIQUE (username),
	CONSTRAINT users_pkey PRIMARY KEY (user_id),
	CONSTRAINT users_user_role_check CHECK (((user_role)::text = ANY ((ARRAY['ADMIN'::character varying, 'USER'::character varying])::text[])))
);

INSERT INTO pos.users
(user_id, created_at, updated_at, active, complete_name, "password", user_role, username, created_by, updated_by)
VALUES('51c06a69-2ad3-4192-81be-9b8cccbf82e0', '2025-09-01 18:13:43.227', '2025-09-01 18:13:43.227', true, 'Usuario Administrador', '$2a$10$UQDcJ1WrgN0I1OUyjpRLZOK3fKpo4UFnnDZUkg13bJpb71F2vWc9S', 'ADMIN', 'admin', 'SYSTEM', 'SYSTEM')
ON CONFLICT (username) DO NOTHING;

-- pos.clients definition

-- Drop table

-- DROP TABLE pos.clients;

CREATE TABLE pos.clients (
	client_id varchar(255) NOT NULL,
	created_at timestamp(6) NOT NULL,
	updated_at timestamp(6) NULL,
	active bool NOT NULL,
	birthdate date NULL,
	complete_name varchar(255) NOT NULL,
	created_by varchar(255) NOT NULL,
	email varchar(255) NULL,
	phone_number varchar(255) NULL,
	updated_by varchar(255) NULL,
	CONSTRAINT clients_pkey PRIMARY KEY (client_id),
	CONSTRAINT uksrv16ica2c1csub334bxjjb59 UNIQUE (email)
);


-- pos.payment_methods definition

-- Drop table

-- DROP TABLE pos.payment_methods;

CREATE TABLE pos.payment_methods (
    code VARCHAR(2) PRIMARY KEY,
    description VARCHAR(100) NOT NULL,
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    -- Canje: permite facturas en 0 y exige el motivo del canje.
    exchange BOOLEAN NOT NULL DEFAULT FALSE
);

INSERT INTO pos.payment_methods (code, description, visible, exchange) VALUES
('01', 'Efectivo', true, false),
('02', 'Tarjeta', true, false),
('03', 'Cheque',false, false),
('04', 'Transferencia o depósito bancario', false, false),
('05', 'Recaudado por un tercero', false, false),
('06', 'SINPE Móvil',true, false),
('07', 'Plataforma digital', false, false),
('99', 'Otros', true, false),
-- Código interno (no corresponde a un código de Hacienda).
('CJ', 'Canje', true, true);


-- pos.items definition

-- Drop table

-- DROP TABLE pos.items;

CREATE TABLE pos.items (
	item_id varchar(255) NOT NULL,
	created_at timestamp(6) NOT NULL,
	updated_at timestamp(6) NULL,
	active bool NOT NULL,
	item_code varchar(255) NULL,
	created_by varchar(255) NOT NULL,
	item_description varchar(255) NULL,
	image_url varchar(255) NULL,
	item_name varchar(255) NULL,
	item_price numeric(38, 2) NULL,
	item_type varchar(255) NOT NULL,
	updated_by varchar(255) NULL,
	CONSTRAINT items_item_type_check CHECK (((item_type)::text = ANY ((ARRAY['PRODUCT'::character varying, 'SERVICE'::character varying])::text[]))),
	CONSTRAINT items_pkey PRIMARY KEY (item_id),
	CONSTRAINT ukn3wi2ihmiiviolnt3ifaxppsk UNIQUE (item_code)
);

-- pos.inventories definition

-- Drop table

-- DROP TABLE pos.inventories;

CREATE TABLE pos.inventories (
	inventory_id varchar(255) NOT NULL,
	created_at timestamp(6) NOT NULL,
	updated_at timestamp(6) NULL,
	created_by varchar(255) NULL,
	max_stock int4 NULL,
	minimum_stock int4 NULL,
	stock int4 NULL,
	item varchar(255) NOT NULL,
	updated_by varchar(255) NULL,
	CONSTRAINT inventories_pkey PRIMARY KEY (inventory_id),
	CONSTRAINT ukmnll2roki25vwt4tsawqtflq3 UNIQUE (item)
);


-- pos.inventories foreign keys

ALTER TABLE pos.inventories ADD CONSTRAINT fk4mxomieau8i6ghobtqlku6dik FOREIGN KEY (item) REFERENCES pos.items(item_id);


-- pos.invoices definition

-- Drop table

-- DROP TABLE pos.invoices;

CREATE TABLE pos.invoices (
	invoice_id varchar(255) NOT NULL,
	created_at timestamp(6) NOT NULL,
	updated_at timestamp(6) NULL,
	annulled bool NULL,
	created_by varchar(255) NULL,
	invoice_date timestamp(6) NULL,
	subtotal numeric(38, 2) NULL,
	total numeric(38, 2) NULL,
	client varchar(255) NULL,
	updated_by varchar(255) NULL,
	payment_method varchar(255) NOT NULL,
	concept varchar(500) NULL,
	CONSTRAINT invoices_pkey PRIMARY KEY (invoice_id)
);


-- pos.invoices foreign keys

ALTER TABLE pos.invoices ADD CONSTRAINT fklyyiyv9xog3wnmbpos1qoefar FOREIGN KEY (client) REFERENCES pos.clients(client_id);
ALTER TABLE pos.invoices ADD CONSTRAINT fktdwjehuax67oeeogcjroc5qxr FOREIGN KEY (payment_method) REFERENCES pos.payment_methods(code);

-- pos.invoice_details definition

-- Drop table

-- DROP TABLE pos.invoice_details;

CREATE TABLE pos.invoice_details (
	invoice_detail_id varchar(255) NOT NULL,
	amount int4 NULL,
	subtotal numeric(38, 2) NULL,
	total numeric(38, 2) NULL,
	invoice varchar(255) NOT NULL,
	item varchar(255) NOT NULL,
	CONSTRAINT invoice_details_pkey PRIMARY KEY (invoice_detail_id)
);


-- pos.invoice_details foreign keys

ALTER TABLE pos.invoice_details ADD CONSTRAINT fk21ri5x7l1idlyd95wfkes3oeh FOREIGN KEY (item) REFERENCES pos.items(item_id);
ALTER TABLE pos.invoice_details ADD CONSTRAINT fkrscjnx6uld5mxyio2hr0gmny FOREIGN KEY (invoice) REFERENCES pos.invoices(invoice_id);


-- pos.update_inventory_on_insert_detail_invoice
-- Descuenta del inventario la cantidad vendida al registrar cada detalle de factura.
-- Los servicios no tienen inventario, por lo que el UPDATE no les afecta.

CREATE OR REPLACE FUNCTION pos.update_inventory_on_insert_detail_invoice()
 RETURNS trigger
 LANGUAGE plpgsql
AS $function$
BEGIN
    UPDATE pos.inventories
    SET stock =  (stock - NEW.amount)
    WHERE item = NEW.item;
    RETURN NEW;
END;
$function$
;

CREATE TRIGGER trg_update_inventory_on_insert_detail_invoice
AFTER INSERT ON pos.invoice_details
FOR EACH ROW
EXECUTE FUNCTION pos.update_inventory_on_insert_detail_invoice();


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


-- pos.expense_categories definition
-- Las categorías creadas por SYSTEM son las predeterminadas: las ve cualquier usuario y solo un ADMIN las modifica.

CREATE TABLE IF NOT EXISTS pos.expense_categories (
	category_id varchar(255) NOT NULL,
	created_at timestamp(6) NOT NULL,
	updated_at timestamp(6) NULL,
	created_by varchar(255) NULL,
	updated_by varchar(255) NULL,
	"name" varchar(100) NOT NULL,
	active bool NOT NULL DEFAULT TRUE,
	CONSTRAINT expense_categories_pkey PRIMARY KEY (category_id)
);

INSERT INTO pos.expense_categories (category_id, created_at, updated_at, created_by, updated_by, "name", active) VALUES
('7b1e2c40-0001-4a6e-9c1a-5f0d3e8a0001', now(), now(), 'SYSTEM', 'SYSTEM', 'Compra de productos', true),
('7b1e2c40-0002-4a6e-9c1a-5f0d3e8a0002', now(), now(), 'SYSTEM', 'SYSTEM', 'Insumos de trabajo', true),
('7b1e2c40-0003-4a6e-9c1a-5f0d3e8a0003', now(), now(), 'SYSTEM', 'SYSTEM', 'Alquiler', true),
('7b1e2c40-0004-4a6e-9c1a-5f0d3e8a0004', now(), now(), 'SYSTEM', 'SYSTEM', 'Servicios públicos', true),
('7b1e2c40-0005-4a6e-9c1a-5f0d3e8a0005', now(), now(), 'SYSTEM', 'SYSTEM', 'Salarios y comisiones', true),
('7b1e2c40-0006-4a6e-9c1a-5f0d3e8a0006', now(), now(), 'SYSTEM', 'SYSTEM', 'Equipo y mantenimiento', true),
('7b1e2c40-0007-4a6e-9c1a-5f0d3e8a0007', now(), now(), 'SYSTEM', 'SYSTEM', 'Publicidad', true),
('7b1e2c40-0008-4a6e-9c1a-5f0d3e8a0008', now(), now(), 'SYSTEM', 'SYSTEM', 'Impuestos y permisos', true),
('7b1e2c40-0009-4a6e-9c1a-5f0d3e8a0009', now(), now(), 'SYSTEM', 'SYSTEM', 'Otros', true)
ON CONFLICT (category_id) DO NOTHING;


-- pos.expenses definition

CREATE TABLE IF NOT EXISTS pos.expenses (
	expense_id varchar(255) NOT NULL,
	created_at timestamp(6) NOT NULL,
	updated_at timestamp(6) NULL,
	created_by varchar(255) NULL,
	updated_by varchar(255) NULL,
	expense_date date NOT NULL,
	category varchar(255) NOT NULL,
	description varchar(255) NOT NULL,
	amount numeric(38, 2) NOT NULL,
	payment_method varchar(255) NOT NULL,
	supplier varchar(150) NULL,
	receipt_number varchar(100) NULL,
	annulled bool NOT NULL DEFAULT FALSE,
	CONSTRAINT expenses_pkey PRIMARY KEY (expense_id),
	CONSTRAINT fk_expenses_category FOREIGN KEY (category) REFERENCES pos.expense_categories(category_id),
	CONSTRAINT fk_expenses_payment_method FOREIGN KEY (payment_method) REFERENCES pos.payment_methods(code)
);

CREATE INDEX IF NOT EXISTS idx_expenses_owner_date ON pos.expenses (created_by, expense_date);


-- pos.expense_details definition
-- Productos comprados en un gasto; al registrarlo se suma su cantidad al inventario.

CREATE TABLE IF NOT EXISTS pos.expense_details (
	expense_detail_id varchar(255) NOT NULL,
	expense varchar(255) NOT NULL,
	item varchar(255) NOT NULL,
	quantity int4 NOT NULL,
	unit_cost numeric(38, 2) NOT NULL,
	total numeric(38, 2) NOT NULL,
	CONSTRAINT expense_details_pkey PRIMARY KEY (expense_detail_id),
	CONSTRAINT fk_expense_details_expense FOREIGN KEY (expense) REFERENCES pos.expenses(expense_id),
	CONSTRAINT fk_expense_details_item FOREIGN KEY (item) REFERENCES pos.items(item_id)
);
