# Gestor de Contactos

Monolito web para que una pequeña empresa gestione sus clientes y proveedores, reemplace las hojas de cálculo y evite contactos duplicados. Proyecto desarrollado como ejercicio técnico para una práctica/junior de desarrollo.

**Demo:** pendiente de acceso al VPS. Al cerrar el Slice 9, `contactos.terandigital.com` no resolvía y no había credenciales de despliegue; no se inventó un deploy.

**Estado:** Slice 0 (documentación), Slice 0.5 (diseño con Stitch), Slice 1 (esqueleto Spring Boot + MySQL), Slice 2 (dominio, esquema y seed), Slice 3 (login JWT en cookie + CSRF), Slice 4 (revocación con versión de token), Slice 5 (lista, búsqueda y detalle), Slice 6 (alta/edición con foto), Slice 7 (archivar/restaurar), Slice 8 (tests de integración y hardening) y Slice 9 (Docker y ZIP) completados. La demo en VPS queda pendiente de acceso.

## Stack

- Java 21 + Spring Boot 3.x + Maven
- Thymeleaf + Bootstrap 5 (WebJar) + CSS mínimo
- Spring Security + Spring Data JPA
- MySQL 8 (H2 para tests)
- JWT en cookie `HttpOnly`, CSRF, BCrypt strength 12

## Qué resuelve

- CRUD de contactos con nombres, apellidos, documento (tipo + número), foto, teléfonos y correos.
- Documento único por tipo: DNI, CE, pasaporte o documento único; el mismo número puede existir en tipos distintos.
- Subtipos con datos propios:
  - `Cliente`: preferencias u observaciones comerciales.
  - `Proveedor`: empresa/rubro y productos o servicios.
- Búsqueda por nombre, apellido, número de documento, teléfono o correo; filtro por tipo y paginación.
- Borrado lógico con “Ver archivados” y restauración.
- Sesión persistente con JWT en cookie y opción “Cerrar todas las sesiones”.
- Validaciones en DTO, servicio y base de datos.
- Foto re-codificada, con nombre aleatorio y servida solo a usuarios autenticados.

## Diseño

La referencia visual se generó con **Stitch** (dirección editorial cálida): login, lista, detalle, formulario y archivados. Los screenshots están en [`docs/design/`](docs/design/) y las decisiones de diseño en [`docs/06-diseno-ui.md`](docs/06-diseno-ui.md). La implementación es propia en Thymeleaf + Bootstrap; no se copia el HTML generado. Las fuentes (Newsreader y Public Sans) se sirven localmente para no depender de CDNs y mantener la CSP cerrada.

## Reglas de negocio

1. **Documento único por tipo**: un documento por contacto, compuesto por tipo + número. DNI: 8 dígitos; CE: 9–12 alfanumérico; pasaporte: 6–12 alfanumérico; documento único: 4–20 alfanumérico. Único por `(tipo, número)`, incluso si el contacto está archivado. El mismo número puede existir en tipos distintos. No se valida el dígito verificador del DNI ni un formato específico de CE/pasaporte (fuera de alcance).
2. **Teléfonos de Perú**:
   - Celular: 9 dígitos, empieza con 9.
   - Fijo Lima/Callao: `01` + 7 dígitos; el abonado empieza con 2–8.
   - Fijo provincias: `0` + código de área + 6 dígitos; el abonado empieza con 2–8.
   - Códigos de área: 41–44, 51–54, 56, 61–67, 72–74, 76, 82–84.
   - Se normalizan `+51`, `0051`, espacios, guiones y paréntesis.
3. **Al menos un medio de contacto**: un teléfono o un correo, no ambos obligatoriamente. Es una interpretación deliberada del enunciado (ver `docs/03`).
4. **Correo**: formato válido, máximo 254 caracteres, minúsculas y **único global**: un correo pertenece a un solo contacto.
5. **Foto**: JPG o PNG, máximo 2 MB, mínimo 200×200; se re-codifica a JPEG para eliminar EXIF y payloads.
6. **Borrado lógico**: el contacto se archiva, no se borra. La lista normal lo excluye; se puede restaurar. El documento sigue ocupado.
7. **Una persona es cliente o proveedor**, no ambos. Si en el futuro necesita ambos roles, el modelo cambia a una relación muchos-a-muchos.

## Decisiones principales

- **Monolito con Thymeleaf** en lugar de SPA + API: el enunciado pide un solo proyecto con pantallas y servidor.
- **`Persona` + `Cliente`/`Proveedor` con herencia `JOINED`**: evita columnas nulas y da sentido a los subtipos.
- **Documento único por tipo**: `tipo_documento` + `numero_documento`; reemplaza el DNI obligatorio y permite clientes peruanos y extranjeros. La unicidad es por tipo, no global.
- **Diseño de referencia con Stitch**: se usa como exploración visual, no como código; la implementación es Thymeleaf + Bootstrap + CSS propio. Fuentes locales para mantener la CSP.
- **JWT en cookie `HttpOnly`**, no en `localStorage`: en Thymeleaf no hay un interceptor de JavaScript que adjunte el header. La cookie viaja sola y el filtro valida el mismo JWT.
- **CSRF obligatorio**: la cookie se envía automáticamente; el token CSRF se agrega con `th:action`.
- **Revocación por versión de token**: `usuario.token_version` + claim `ver`; “Cerrar todas las sesiones” incrementa la versión. Mismo patrón usado en el proyecto Depósito.
- **BCrypt strength 12**: lento a propósito; SHA-256 es rápido y no sirve para contraseñas.
- **Sin CORS**: el monolito es mismo origen; CORS no protege, solo relaja la política del navegador.
- **`schema.sql` + `ddl-auto=validate`**: esquema explícito y reproducible.
- **Sin registro público**: usuario semilla y README con instrucciones para crear otro.
- **Sin dashboard ni CSV**: el enunciado premia lo pequeño y bien pensado; quedan como mejoras futuras.

## Cómo levantar

### Todo con Docker

```bash
cp .env.example .env
# Editar .env y definir CONTACTOS_JWT_SECRET
docker compose up -d --build
```

La app queda en `http://localhost:8080` y MySQL en `localhost:3308`. El compose espera a que MySQL esté healthy antes de arrancar la app y usa los volúmenes `mysql_data` y `uploads_data`.

### Requisitos

- Java 21
- Maven 3.9+
- MySQL 8 (o Docker)

### 1. Base de datos

Con Docker:

```bash
docker compose up -d db
```

El compose publica MySQL en `localhost:3308` para no chocar con los MySQL locales que ya usan 3306 y 3307. Si usás un MySQL propio, cambiá `CONTACTOS_DB_URL` en `.env`.

O manualmente en MySQL:

```sql
CREATE DATABASE contactos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'contactos'@'localhost' IDENTIFIED BY 'contactos_dev';
GRANT ALL PRIVILEGES ON contactos.* TO 'contactos'@'localhost';
FLUSH PRIVILEGES;
```

### 2. Variables de entorno

```bash
cp .env.example .env
```

Completar `.env`:

- `CONTACTOS_DB_URL`, `CONTACTOS_DB_USER`, `CONTACTOS_DB_PASSWORD`
- `CONTACTOS_DB_NAME` y `CONTACTOS_DB_ROOT_PASSWORD`: solo para el MySQL del compose.
- `CONTACTOS_JWT_SECRET`: base64 de al menos 32 bytes aleatorios.
- `CONTACTOS_UPLOAD_DIR`: carpeta de fotos.
- `CONTACTOS_COOKIE_SECURE`: `false` en HTTP local, `true` detrás de HTTPS.
- `CONTACTOS_SEED_DEMO_DATA`: `true` para sembrar contactos ficticios si la base está vacía.
- `SPRING_PROFILES_ACTIVE`: `prod` en el VPS; el compose local ya lo usa por defecto.

Generar un secreto en PowerShell:

```powershell
$b = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
[Convert]::ToBase64String($b)
```

### 3. Ejecutar

```bash
mvn spring-boot:run
```

Abrir `http://localhost:8080`.

### Usuario demo

- Email: `admin@demo.local`
- Contraseña: `Admin123!`

Cambiar estas credenciales en cualquier despliegue real. El seed solo crea datos ficticios.

### Crear otro usuario de prueba

El seed ya crea `admin@demo.local`. Para crear otro usuario con la misma contraseña demo, copiá el hash existente:

```sql
INSERT IGNORE INTO usuario (nombre, email, password_hash, token_version, creado_en)
SELECT 'Prueba', 'prueba@demo.local', password_hash, 0, NOW(6)
FROM usuario
WHERE email = 'admin@demo.local';
```

En un despliegue real, generá un hash BCrypt strength 12 propio y no reutilices la contraseña demo. La aplicación no tiene registro público: los usuarios se crean por SQL o por el seed.

## Tests

```bash
mvn test
```

Los tests actuales cubren:

1. Acceso a `/` sin sesión redirige al login.
2. La página de login responde.
3. Login válido con `admin@demo.local` y acceso al home con la cookie.
4. Persistencia de un cliente con teléfono y correo.
5. Documento duplicado rechazado.
6. Correo duplicado global rechazado.
7. Token viejo rechazado tras “Cerrar todas las sesiones”.
8. Lista de contactos responde y muestra el estado vacío.
9. Validadores de documento y teléfono (normalización y rechazos).
10. Archivar, excluir de la lista, bloquear edición y restaurar un contacto.
11. Documento duplicado, mismo número en tipos distintos, teléfono inválido, sin medio de contacto y correo duplicado desde el formulario.
12. CSRF ausente, cabeceras de seguridad, cookie de sesión y error 404 sin detalles.
13. Uploads: tamaño, dimensiones, contenido real y path traversal.
14. Token CSRF estable entre requests autenticados.

La suite de integración se completó en el Slice 8; el test de CSRF se agregó al corregir la demo.

## Estructura

```text
src/main/java/com/terandigital/contactos/
  bootstrap/     Seed de datos ficticios
  config/        Seguridad, JWT, CSRF, beans
  controller/    Vistas y formularios
  dto/           Formularios y validaciones
  model/         Persona, Cliente, Proveedor, Telefono, Correo, Usuario, TipoDocumento
  repository/    Spring Data JPA
  service/       Reglas de negocio
  validation/    Validadores de documento, teléfono y medios de contacto
src/main/resources/
  templates/     Thymeleaf
  static/        CSS, fuentes e imágenes
  schema.sql     Esquema MySQL
  data.sql       Usuario demo
docs/            Alcance, reglas, decisiones, diseño, trabajo con IA y despliegue
docs/design/     Screenshots de referencia generados con Stitch
```

## Cómo trabajé con IA

Usé un agente de código (OpenCode) con instrucciones en `AGENTS.md`. El flujo fue: definir alcance y reglas primero, implementar en tandas pequeñas, revisar cada cambio, ejecutar tests y verificar manualmente. Para la UI usé **Stitch** como referencia visual (5 pantallas) y después implementé en Thymeleaf + Bootstrap con CSS propio. La bitácora real, con correcciones y descartes, está en `docs/04-trabajo-con-ia.md`; las decisiones de diseño, en `docs/06-diseno-ui.md`.

## Qué mejoraría con más tiempo

- Rate limiting en login y bloqueo temporal por intentos fallidos.
- Refresh token con rotación e invalidación del anterior.
- Almacenamiento de fotos en objeto (S3/MinIO) en lugar de disco local.
- Migraciones versionadas (Flyway/Liquibase) cuando el esquema evolucione.
- Roles y aislamiento multi-empresa.
- Auditoría de cambios (quién editó qué).
- Importación desde CSV/Excel, que es el problema original de la empresa.
- Dashboard y exportación CSV.
- Validación específica de CE/pasaporte y del dígito verificador del DNI.

## Documentación

- [`docs/01-alcance-y-funcionalidades.md`](docs/01-alcance-y-funcionalidades.md)
- [`docs/02-modelo-y-reglas.md`](docs/02-modelo-y-reglas.md)
- [`docs/03-decisiones-tecnicas.md`](docs/03-decisiones-tecnicas.md)
- [`docs/04-trabajo-con-ia.md`](docs/04-trabajo-con-ia.md)
- [`docs/05-despliegue.md`](docs/05-despliegue.md)
- [`docs/06-diseno-ui.md`](docs/06-diseno-ui.md)
- [`docs/07-avance.md`](docs/07-avance.md)
- [`AGENTS.md`](AGENTS.md)
