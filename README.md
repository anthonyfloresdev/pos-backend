# POS API - Sistema de Punto de Venta

[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://www.java.com)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Maven](https://img.shields.io/badge/Maven-3.8+-blue.svg)](https://maven.apache.org)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16+-blue.svg)](https://www.postgresql.org)
[![Docker](https://img.shields.io/badge/Docker-20+-blue.svg)](https://www.docker.com)
[![SendGrid](https://img.shields.io/badge/SendGrid-Email-blue.svg)](https://sendgrid.com)
[![AWS SES](https://img.shields.io/badge/AWS%20SES-Email-orange.svg?logo=amazon-aws&logoColor=white)](https://aws.amazon.com/ses/)
[![SMTP](https://img.shields.io/badge/SMTP-Email-gray.svg)](https://en.wikipedia.org/wiki/Simple_Mail_Transfer_Protocol)

## 📋 Descripción

API REST en Spring Boot para la gestión de un punto de venta (POS). Permite administrar clientes, productos, servicios e inventario, emitir facturas y enviarlas por correo con una plantilla HTML personalizable, y registrar los gastos del negocio para comparar ingresos vs gastos. Cada usuario trabaja con sus propios datos y el administrador tiene acceso a todo.

## ✨ Características Principales

- 👥 **Clientes**: CRUD completo con búsqueda y paginación.
- 🛍️ **Items**:
    - **Productos**: con control de inventario automático.
    - **Servicios**: sin manejo de inventario.
- 🧾 **Facturación**: creación, consulta por rango de fechas, totales y anulación.
- 💳 **Métodos de pago**: catálogo de métodos de pago, incluido **Canje** (permite facturas en 0 y exige el motivo).
- 💸 **Gastos**: registro de gastos por categoría; las compras de productos suman stock al inventario.
- 📊 **Tablero**: resumen del día, balance de ingresos vs gastos por período o acumulado (con desglose por método de pago y por categoría), movimientos del día y productos por reponer.
- 📧 **Envío por correo**: comprobante HTML con SendGrid, AWS SES o SMTP.
- 🎨 **Marca configurable**: colores, tipografía y logo de los correos se definen por variables de entorno, sin tocar la plantilla.
- 🔐 **Seguridad JWT**: access token + refresh token con Spring Security.
- 👤 **Acceso por usuario**: un `USER` solo ve y modifica lo que creó; un `ADMIN` ve todo.
- 🐳 **Docker Ready**: API y PostgreSQL con Docker Compose; la base se inicializa sola.

## 🚀 Tecnologías Utilizadas

- **Backend**: Spring Boot 3.5, Java 17, Maven
- **Seguridad**: Spring Security + JWT (jjwt)
- **Base de datos**: PostgreSQL 16, Spring Data JPA / Hibernate (Specifications para filtros)
- **Correo**: SendGrid API / AWS SES / SMTP (se usa uno de los tres)
- **Plantillas**: Thymeleaf
- **Pruebas**: JUnit 5, Mockito, AssertJ
- **Contenedores**: Docker y Docker Compose

## 🛠️ Instalación y Configuración

### Prerrequisitos

- Java 17+
- Maven 3.8+ (opcional: el proyecto incluye Maven Wrapper `mvnw`)
- Docker y Docker Compose
- Una cuenta de SendGrid, AWS SES o un servidor SMTP (para el envío de correos)

### 1. Clonar el repositorio

```bash
git clone https://github.com/anthonyfloresdev/pos-backend.git
cd pos-backend
```

### 2. Configurar las variables de entorno

Copia la plantilla y completa los valores:

```bash
cp .env.example .env
```

El archivo [`.env.example`](.env.example) documenta cada variable. Resumen:

| Grupo | Variables | Notas |
|-------|-----------|-------|
| Base de datos | `DB_HOST`, `DB_EXTERNAL_PORT`, `DB_NAME`, `DB_SCHEMA`, `DB_USER`, `DB_PASSWORD` | `sql/init.sql` usa el esquema `pos`. |
| Seguridad | `SECRET_KEY` | Clave para firmar los JWT, mínimo 32 caracteres (`openssl rand -base64 48`). |
| Aplicación | `CONTEXT_PATH_URL` | Prefijo de la API, por ejemplo `/api`. |
| Correo SMTP | `SMTP_HOST`, `SMTP_PORT`, `SMTP_SECURE`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` | Proveedor por defecto. |
| Correo SendGrid | `SEND_GRID_API_KEY`, `SEND_GRID_FROM_EMAIL` | |
| Correo AWS SES | `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`, `AWS_FROM_EMAIL` | |
| Empresa | `COMPANY_NAME`, `COMPANY_ADDRESS`, `COMPANY_PHONE`, `COMPANY_EMAIL` | Datos que aparecen en el comprobante. |
| Marca (opcional) | `BRAND_PRIMARY_COLOR`, `BRAND_HEADER_COLOR`, `BRAND_TITLE_FONT`, `BRAND_SHOW_STRIPE`, `APP_LOGO_PATH` | Ver la sección siguiente. |

> Solo necesitas completar el bloque del proveedor de correo que uses, pero las demás variables deben existir (pueden quedar vacías).
>
> El archivo `.env` se lee en **UTF-8**, así que puedes usar tildes y ñ (por ejemplo `San José`).
> Las variables de entorno del sistema (las que pasa Docker) tienen prioridad sobre el `.env`.

### 3. Personalizar la marca de los correos (opcional)

El comprobante enviado por correo se adapta a cada negocio sin modificar la plantilla:

| Variable | Descripción | Por defecto |
|----------|-------------|-------------|
| `BRAND_PRIMARY_COLOR` | Color de acento (línea del total, franja, caja del motivo de canje). Formato `#RRGGBB`. | `#2E6DB4` |
| `BRAND_HEADER_COLOR` | Fondo del encabezado y del pie. El color del texto se ajusta solo (claro u oscuro). | `#1F1F1F` |
| `BRAND_TITLE_FONT` | Lista CSS de tipografías para títulos y total. La primera se carga de Google Fonts; si el cliente de correo no la soporta se usan las siguientes. | Helvetica, Arial |
| `BRAND_SHOW_STRIPE` | Muestra una franja decorativa con los dos colores bajo el encabezado. Si es `false` se muestra una línea simple del color de acento. | `false` |
| `APP_LOGO_PATH` | Ruta a un logo (PNG o JPG) fuera del proyecto. Útil para usar la misma imagen de Docker en varios despliegues montando el archivo como volumen. | `src/main/resources/static/logo.png` |

Ejemplo:

```env
BRAND_PRIMARY_COLOR="#0F766E"
BRAND_HEADER_COLOR="#111827"
BRAND_TITLE_FONT="Montserrat, Arial, sans-serif"
BRAND_SHOW_STRIPE=true
```

Logo:

1. Coloca el logo en `src/main/resources/static/logo.png` o indica su ruta en `APP_LOGO_PATH` (el logo está en `.gitignore`).
2. Formato recomendado: PNG, alrededor de 240x240 px (se muestra a 120 px de ancho).
3. Si no hay logo, el encabezado muestra el nombre de la empresa (`COMPANY_NAME`).
4. Para que el logo se integre con el encabezado, usa en `BRAND_HEADER_COLOR` el mismo color de fondo del logo.

### 4. Ejecutar con Docker Compose

```bash
# Construir y levantar la API y la base de datos
docker compose up -d --build

# Ver logs
docker compose logs -f

# Estado de los contenedores
docker compose ps

# Detener
docker compose down
```

La API queda disponible en `http://localhost:8080${CONTEXT_PATH_URL}` (por ejemplo `http://localhost:8080/api`).

**🗄️ Importante**: en el primer arranque PostgreSQL ejecuta `sql/init.sql`, que crea el esquema, las tablas, los métodos de pago y el usuario administrador. El script solo corre cuando el volumen de datos está vacío.

### 5. Ejecutar en desarrollo (sin Docker)

Necesitas un PostgreSQL accesible (puede ser solo el servicio `postgres-db` de Docker Compose) y `DB_HOST=localhost` en el `.env`.

```bash
# Si mvnw no tiene permisos de ejecución (Linux/macOS)
chmod +x mvnw

# Compilar y ejecutar las pruebas (en Windows: mvnw.cmd)
./mvnw clean install

# Ejecutar la aplicación
./mvnw spring-boot:run

# O ejecutar el JAR compilado
java -jar target/pos-backend-0.0.1-SNAPSHOT.jar
```

### 6. Ejecutar las pruebas

```bash
./mvnw test
```

## 📧 Sistema de Correos

El proveedor activo se define en `EmailSenderService.java` (por defecto SMTP):

```java
// Opciones disponibles: EmailSenderProvider.SENDGRID | AWS_SES | SMTP
this.provider = EmailSenderProvider.SMTP;
```

### SMTP

Opción recomendada si tu VPS bloquea los puertos de servicios externos. Funciona con cualquier proveedor estándar (Gmail, Outlook, Zoho, servidor propio, etc.).

```env
SMTP_HOST=smtp.example.com
SMTP_PORT=587
SMTP_SECURE=false
SMTP_USERNAME=usuario@example.com
SMTP_PASSWORD=contraseña_smtp
SMTP_FROM=noreply@example.com
```

> **`SMTP_SECURE`:**
> - `false` (por defecto) → **STARTTLS** en el puerto `587` (recomendado).
> - `true` → **SSL/TLS** directo en el puerto `465`.

### SendGrid

1. Crea una cuenta en [SendGrid](https://sendgrid.com).
2. Genera una API Key en *Settings > API Keys*.
3. Verifica el remitente o el dominio.

```env
SEND_GRID_API_KEY=tu_api_key
SEND_GRID_FROM_EMAIL=remitente_verificado@example.com
```

### AWS SES

1. Configura [AWS SES](https://aws.amazon.com/ses/) y verifica el dominio o el correo remitente.
2. Crea credenciales de acceso con [IAM](https://aws.amazon.com/iam/).

```env
AWS_ACCESS_KEY_ID=tu_access_key_id
AWS_SECRET_ACCESS_KEY=tu_secret_access_key
AWS_REGION=us-east-1
AWS_FROM_EMAIL=remitente_verificado@example.com
```

### Plantilla del comprobante

La plantilla Thymeleaf `templates/invoice.html` incluye:

- ✅ Logo o nombre de la empresa, con los colores de la marca
- ✅ Datos de la empresa y del cliente
- ✅ Detalle de productos y servicios
- ✅ Subtotal y total
- ✅ Método de pago y, si es un canje, su motivo
- ✅ Diseño adaptable para clientes de correo

El comprobante se envía automáticamente al crear una factura si el cliente tiene correo registrado.

## 🔌 Endpoints

Todas las rutas llevan el prefijo `CONTEXT_PATH_URL` (por ejemplo `/api`). Los listados son paginados con `page` y `size`.

| Recurso | Endpoints principales |
|---------|-----------------------|
| Autenticación | `POST /v1/auth/authenticate`, `POST /v1/auth/refresh` |
| Clientes | `GET/POST/PUT /v1/clients`, `GET/DELETE /v1/clients/{id}`, `GET /v1/clients/all` (ADMIN) |
| Items | `GET/POST/PUT /v1/items` (filtros `type`, `search`), `GET/DELETE /v1/items/{id}`, `GET /v1/items/all` (ADMIN) |
| Inventario | `GET/POST/PUT /v1/inventories`, `GET/DELETE /v1/inventories/{id}` |
| Facturas | `GET/POST/PUT /v1/invoices` (`initialDate`, `endDate`), `GET /v1/invoices/total`, `GET/DELETE /v1/invoices/{id}`, `GET /v1/invoices/all` (ADMIN) |
| Métodos de pago | `GET /v1/payment-methods` |
| Gastos | `GET/POST/PUT /v1/expenses` (`initialDate`, `endDate`, filtros `categoryId`, `search`), `GET /v1/expenses/total`, `GET/DELETE /v1/expenses/{id}`, `GET /v1/expenses/all` (ADMIN) |
| Categorías de gastos | `GET/POST/PUT /v1/expense-categories`, `GET/DELETE /v1/expense-categories/{id}` |
| Tablero | `GET /v1/dashboard/summary?date=YYYY-MM-DD`, `GET /v1/dashboard/balance?initialDate=…&endDate=…`, `GET /v1/dashboard/movements?date=…&limit=20`, `GET /v1/dashboard/low-stock` |
| Usuarios | `GET/POST/PUT /v1/users`, `GET /v1/users/me`, `GET/DELETE /v1/users/{id}` |

En los listados, un `ADMIN` puede enviar el parámetro `username` para consultar los datos de otro usuario. Las rutas `/byUser/...` se mantienen por compatibilidad con versiones anteriores, pero están obsoletas.

## 🏢 Lógica de Negocio

### Perfil y contraseñas

- `GET /v1/users/me` devuelve el usuario con la sesión iniciada (la app lo usa para conocer su id).
- `PUT /v1/users` cambia el nombre completo y, si se envía, la contraseña. Un usuario solo puede modificarse a sí mismo; un `ADMIN` puede modificar a cualquiera y restablecer contraseñas.
- El nombre completo se guarda sin espacios al inicio ni al final, no puede quedar vacío y tiene un máximo de 100 caracteres. La contraseña debe tener al menos 8 caracteres, al crear y al actualizar.
- Al cambiar una contraseña se guarda la fecha del cambio (`password_changed_at`) y los tokens emitidos antes dejan de ser válidos: se cierran las sesiones en los demás dispositivos. Quien la cambió vuelve a iniciar sesión con la contraseña nueva para obtener tokens nuevos.

### Items: productos vs servicios

```json
// Servicio (sin inventario)
{
  "code": "SERV-001",
  "name": "Corte de cabello",
  "description": "Corte clásico.",
  "type": "SERVICE",
  "price": 8000.00,
  "active": true
}
```

```json
// Producto (con inventario)
{
  "code": "PROD-001",
  "name": "Fijador de cabello",
  "description": "Fijador de alta fijación.",
  "type": "PRODUCT",
  "price": 6000.00,
  "active": true,
  "inventory": {
    "stock": 10,
    "minimumStock": 2,
    "maxStock": 50
  }
}
```

### Proceso de facturación

1. **Crear factura** → cliente, items (productos y servicios) y método de pago.
2. **Validar stock** → solo para productos.
3. **Calcular totales** → subtotal y total. Con el método **Canje** se permite total 0 y el motivo es obligatorio.
4. **Guardar la factura** en la base de datos.
5. **Actualizar inventario** → se descuenta el stock de los productos.
6. **Enviar el comprobante** por correo si el cliente tiene email.

### Tablero

Todos los endpoints del tablero devuelven los datos del usuario autenticado; un ADMIN puede pasar `username` para ver los de otro. Se recomienda enviar la fecha local del dispositivo.

- **`/balance`**: ingresos, gastos y balance del rango, con la cantidad de facturas y de gastos, el desglose **por método de pago** (lo que entró, salió y quedó en cada uno; los métodos visibles aparecen siempre y Canje se omite porque no mueve dinero) y los gastos por categoría. Sin `initialDate` devuelve el **acumulado** de todo el historial hasta `endDate`.
- **`/movements`**: facturas y gastos de un día en una sola lista. Las facturas van por hora, de la más reciente a la más antigua; los gastos, que solo guardan el día, van al final.
- **`/low-stock`**: productos activos cuyo stock llegó al mínimo configurado en su inventario.

### Gastos

Los gastos son las salidas de dinero del negocio. La ganancia del período se calcula como **ingresos (facturas) − gastos**, con `GET /v1/dashboard/balance`.

- **Gasto simple** (alquiler, luz, salarios…): se indica el monto.
- **Compra de productos**: se envían detalles (producto, cantidad y costo unitario). El monto se calcula con los detalles y la cantidad se **suma al stock** de cada producto.
- **Editar**: se pueden cambiar los datos generales (fecha, categoría, descripción, método de pago, proveedor, comprobante) y el monto de un gasto simple. Los detalles de una compra no se editan; para corregirlos se anula el gasto y se registra de nuevo.
- **Anular** (`DELETE`): el gasto deja de contar en los totales y, si era una compra, se resta del stock lo que había sumado. No se permite si el stock actual es menor a lo comprado.
- Ajustar el inventario a mano no genera gastos: solo las compras mueven dinero y stock a la vez.
- El método de pago **Canje** no aplica a los gastos: es un intercambio sin dinero.

```json
// Compra de productos
{
  "date": "2026-12-02",
  "category": { "id": "7b1e2c40-0001-4a6e-9c1a-5f0d3e8a0001" },
  "description": "Compra de ceras",
  "paymentMethod": { "code": "01" },
  "supplier": "Distribuidora XYZ",
  "receiptNumber": "F-00123",
  "details": [
    { "item": { "id": "<id del producto>" }, "quantity": 5, "unitCost": 2500 }
  ]
}
```

**Categorías:** `sql/init.sql` crea categorías predeterminadas (Compra de productos, Insumos de trabajo, Alquiler, Servicios públicos, Salarios y comisiones, Equipo y mantenimiento, Publicidad, Impuestos y permisos, Otros). Las ve cualquier usuario y solo un `ADMIN` las modifica. Cada usuario puede crear, editar y eliminar sus propias categorías; el campo `editable` indica si el usuario actual puede modificarla. Eliminar una categoría la desactiva: los gastos que ya la usan la conservan.

### Roles y acceso a los datos

| Rol | Acceso |
|-----|--------|
| `ADMIN` | Ve y gestiona los datos de todos los usuarios; administra usuarios. |
| `USER` | Solo ve y modifica los clientes, items, facturas, gastos y categorías de gastos que él creó (más las categorías predeterminadas). |

La propiedad de cada registro se toma de la auditoría (`created_by`), por lo que no depende de lo que envíe el cliente.

## 🗄️ Base de Datos

### Inicialización

`sql/init.sql` crea el esquema `pos`, las tablas, el catálogo de métodos de pago, las categorías de gastos predeterminadas y el usuario administrador. Si cambias `DB_SCHEMA` en el `.env`, ajusta también el esquema en el script.

### Migraciones

Los cambios de estructura para bases ya existentes están en `sql/migrations/`. Son idempotentes y se ejecutan manualmente, en orden, una vez por despliegue:

```bash
docker exec -i pos-db psql -U $DB_USER -d $DB_NAME < sql/migrations/001_metodo_pago_canje.sql
docker exec -i pos-db psql -U $DB_USER -d $DB_NAME < sql/migrations/002_modulo_gastos.sql
docker exec -i pos-db psql -U $DB_USER -d $DB_NAME < sql/migrations/003_devolver_stock_al_anular_factura.sql
docker exec -i pos-db psql -U $DB_USER -d $DB_NAME < sql/migrations/004_fecha_cambio_contrasena.sql
```

Ejecuta las migraciones **antes** de iniciar la nueva versión de la API.

Las instalaciones nuevas no las necesitan: `init.sql` ya incluye esos cambios.

### Tablas

- **users**: usuarios del sistema (autenticación y rol).
- **clients**: clientes.
- **items**: productos y servicios.
- **inventories**: stock de los productos.
- **payment_methods**: métodos de pago.
- **invoices**: cabecera de facturas.
- **invoice_details**: detalle de items por factura.
- **expense_categories**: categorías de gastos.
- **expenses**: gastos.
- **expense_details**: productos comprados en un gasto.

### Usuario administrador por defecto

| Usuario | Contraseña |
|---------|------------|
| `admin` | `173946.$$` |

> ⚠️ **Cambia esta contraseña antes de usar el sistema en producción.** Es pública porque está en este repositorio. Puedes cambiarla desde `PUT /v1/users` o reemplazar el hash en `sql/init.sql` por uno generado con `BCryptPasswordEncoder`.

## 🔒 Seguridad

```bash
# Login
curl -X POST http://localhost:8080/api/v1/auth/authenticate \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"<tu_contraseña>"}'

# Peticiones autenticadas
Authorization: Bearer <jwt_token>
```

- ✅ Rutas públicas: `/v1/auth/**`
- 🔒 Rutas protegidas: todas las demás
- ⏰ Access token: expira a los 15 minutos
- 🔄 Refresh token: expira a los 7 días
- 🚫 Un usuario desactivado no puede autenticarse ni renovar su token

## 🤝 Contribuir

1. Haz un fork del proyecto.
2. Crea una rama (`git checkout -b feature/nueva-funcionalidad`).
3. Haz commit de los cambios (`git commit -m 'Agregar nueva funcionalidad'`).
4. Sube la rama (`git push origin feature/nueva-funcionalidad`).
5. Abre un Pull Request.

## 📝 Licencia

Este proyecto está bajo la licencia MIT. Ver [LICENSE](LICENSE) para más detalles.

## 👨‍💻 Autor

**Anthony Flores Boza**
- GitHub: [@anthonyfloresdev](https://github.com/anthonyfloresdev)
- LinkedIn: [Anthony Flores Boza](https://www.linkedin.com/in/anthony-flores-boza-1b0533212)
- Email: contacto@anthonyflores.dev

---

⭐ ¡Si te gusta este proyecto, dale una estrella en GitHub!
