# Gestor de Contactos

Monolito web para que una pequeña empresa gestione sus clientes y proveedores, reemplace las hojas de cálculo y evite contactos duplicados. Proyecto desarrollado como ejercicio técnico para una práctica/junior de desarrollo.

**Demo:** pendiente de despliegue en `https://contactos.terandigital.com`.

**Estado:** alcance, modelo, reglas y decisiones documentadas. Implementación en curso por tandas.

## Stack

- Java 21 + Spring Boot 3.x + Maven
- Thymeleaf + Bootstrap 5 (WebJar) + CSS mínimo
- Spring Security + Spring Data JPA
- MySQL 8 (H2 para tests)
- JWT en cookie `HttpOnly`, CSRF, BCrypt strength 12

## Qué resuelve

- CRUD de contactos con nombres, apellidos, DNI, foto, teléfonos y correos.
- Subtipos con datos propios:
  - `Cliente`: preferencias u observaciones comerciales.
  - `Proveedor`: empresa/rubro y productos o servicios.
- Búsqueda por nombre, apellido, DNI, teléfono o correo; filtro por tipo y paginación.
- Borrado lógico con “Ver archivados” y restauración.
- Sesión persistente con JWT en cookie y opción “Cerrar todas las sesiones”.
- Validaciones en DTO, servicio y base de datos.
- Foto re-codificada, con nombre aleatorio y servida solo a usuarios autenticados.

## Reglas de negocio

1. **DNI único**: exactamente 8 dígitos, `CHAR(8)`, único incluso si el contacto está archivado. No se valida el dígito verificador (fuera de alcance).
2. **Teléfonos de Perú**:
   - Celular: 9 dígitos, empieza con 9.
   - Fijo Lima/Callao: `01` + 7 dígitos; el abonado empieza con 2–8.
   - Fijo provincias: `0` + código de área + 6 dígitos; el abonado empieza con 2–8.
   - Códigos de área: 41–44, 51–54, 56, 61–67, 72–74, 76, 82–84.
   - Se normalizan `+51`, `0051`, espacios, guiones y paréntesis.
3. **Al menos un medio de contacto**: un teléfono o un correo, no ambos obligatoriamente. Es una interpretación deliberada del enunciado (ver `docs/03`).
4. **Correo**: formato válido, máximo 254 caracteres, minúsculas y único por contacto.
5. **Foto**: JPG o PNG, máximo 2 MB, mínimo 200×200; se re-codifica a JPEG para eliminar EXIF y payloads.
6. **Borrado lógico**: el contacto se archiva, no se borra. La lista normal lo excluye; se puede restaurar. El DNI sigue ocupado.
7. **Una persona es cliente o proveedor**, no ambos. Si en el futuro necesita ambos roles, el modelo cambia a una relación muchos-a-muchos.

## Decisiones principales

- **Monolito con Thymeleaf** en lugar de SPA + API: el enunciado pide un solo proyecto con pantallas y servidor.
- **`Persona` + `Cliente`/`Proveedor` con herencia `JOINED`**: evita columnas nulas y da sentido a los subtipos.
- **JWT en cookie `HttpOnly`**, no en `localStorage`: en Thymeleaf no hay un interceptor de JavaScript que adjunte el header. La cookie viaja sola y el filtro valida el mismo JWT.
- **CSRF obligatorio**: la cookie se envía automáticamente; el token CSRF se agrega con `th:action`.
- **Revocación por versión de token**: `usuario.token_version` + claim `ver`; “Cerrar todas las sesiones” incrementa la versión. Mismo patrón usado en el proyecto Depósito.
- **BCrypt strength 12**: lento a propósito; SHA-256 es rápido y no sirve para contraseñas.
- **Sin CORS**: el monolito es mismo origen; CORS no protege, solo relaja la política del navegador.
- **`schema.sql` + `ddl-auto=validate`**: esquema explícito y reproducible.
- **Sin registro público**: usuario semilla y README con instrucciones para crear otro.
- **Sin dashboard ni CSV**: el enunciado premia lo pequeño y bien pensado; quedan como mejoras futuras.

## Cómo levantar

### Requisitos

- Java 21
- Maven 3.9+
- MySQL 8 (o Docker)

### 1. Base de datos

Con Docker:

```bash
docker compose up -d db
```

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

- `DB_URL`, `DB_USER`, `DB_PASSWORD`
- `JWT_SECRET`: base64 de al menos 32 bytes aleatorios.
- `APP_UPLOAD_DIR`: carpeta de fotos.
- `APP_COOKIE_SECURE`: `false` en HTTP local, `true` detrás de HTTPS.
- `APP_SEED_DEMO_DATA`: `true` para sembrar contactos ficticios si la base está vacía.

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

## Tests

```bash
mvn test
```

Los tests de integración cubren:

1. DNI duplicado.
2. Teléfono inválido.
3. Contacto sin teléfono ni correo.
4. Acceso sin sesión.
5. Token revocado por “Cerrar todas las sesiones”.

## Estructura

```text
src/main/java/com/terandigital/contactos/
  config/        Seguridad, JWT, CSRF, beans
  controller/    Vistas y formularios
  dto/           Formularios y validaciones
  model/         Persona, Cliente, Proveedor, Telefono, Correo, Usuario
  repository/    Spring Data JPA
  service/       Reglas de negocio
  validation/    Validadores de DNI, teléfono y medios de contacto
src/main/resources/
  templates/     Thymeleaf
  static/        CSS e imágenes
  schema.sql     Esquema MySQL
  data.sql       Usuario demo
docs/            Alcance, reglas, decisiones, trabajo con IA y despliegue
```

## Cómo trabajé con IA

Usé un agente de código (OpenCode) con instrucciones en `AGENTS.md`. El flujo fue: definir alcance y reglas primero, implementar en tandas pequeñas, revisar cada cambio, ejecutar tests y verificar manualmente. La bitácora real, con correcciones y descartes, está en `docs/04-trabajo-con-ia.md`.

## Qué mejoraría con más tiempo

- Rate limiting en login y bloqueo temporal por intentos fallidos.
- Refresh token con rotación e invalidación del anterior.
- Almacenamiento de fotos en objeto (S3/MinIO) en lugar de disco local.
- Migraciones versionadas (Flyway/Liquibase) cuando el esquema evolucione.
- Roles y aislamiento multi-empresa.
- Auditoría de cambios (quién editó qué).
- Importación desde CSV/Excel, que es el problema original de la empresa.
- Dashboard y exportación CSV.
- Validación del dígito verificador del DNI.

## Documentación

- [`docs/01-alcance-y-funcionalidades.md`](docs/01-alcance-y-funcionalidades.md)
- [`docs/02-modelo-y-reglas.md`](docs/02-modelo-y-reglas.md)
- [`docs/03-decisiones-tecnicas.md`](docs/03-decisiones-tecnicas.md)
- [`docs/04-trabajo-con-ia.md`](docs/04-trabajo-con-ia.md)
- [`docs/05-despliegue.md`](docs/05-despliegue.md)
- [`AGENTS.md`](AGENTS.md)
