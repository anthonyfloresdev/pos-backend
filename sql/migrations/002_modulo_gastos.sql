-- Agrega el módulo de gastos (categorías, gastos y detalles de compra) a una base de datos existente.
-- Es idempotente: se puede ejecutar más de una vez sin efectos adicionales.
-- Ejecutar una vez en cada despliegue existente (las instalaciones nuevas ya lo traen en init.sql).
-- Debe ejecutarse antes de iniciar la nueva versión de la API, para que las tablas tengan las llaves foráneas y las categorías iniciales.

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
