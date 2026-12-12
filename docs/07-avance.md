# 07 — Avance de implementación

## Estado general

| Slice | Contenido | Estado | Commit |
|---|---|---|---|
| 0 | Documento único por tipo, reglas, decisiones y plan | Completado | `358b652` |
| 0.5 | Referencia visual con Stitch, 5 screenshots y `docs/06` | Completado | `ae7773d` |
| 1 | Esqueleto Spring Boot, MySQL, portada y test de contexto | Completado y aprobado | `872c406` |
| 2 | Dominio, esquema completo y seed | Completado y aprobado | `b3f474f` + `6c71b64` |
| 2.1 | Correo único global | Completado | `refactor: make email globally unique` |
| 3 | Login/logout con JWT en cookie y CSRF | Autorizado / en curso | — |
| 4 | Revocación con versión de token | Pendiente | — |
| 5 | Lista, búsqueda, filtros, paginación y detalle | Pendiente | — |
| 6 | Alta/edición, validadores y foto | Pendiente | — |
| 7 | Archivar/restaurar | Pendiente | — |
| 8 | Tests de integración y hardening | Pendiente | — |
| 9 | Docker, despliegue y ZIP | Pendiente | — |

## Validación humana

- **Slice 1:** revisado y aprobado manualmente por Luis el **2026-12-11**. Autorizó continuar con el Slice 2. Commit verificado: `872c406`.
- **Slice 2:** revisado y aprobado manualmente por Luis el **2026-12-11**. Autorizó continuar con el Slice 3. En esa revisión se cuestionó la unicidad del correo y se aprobó el cambio a unique global (Slice 2.1).

## Slice 0 — Documentación

- Se reemplazó el DNI obligatorio por **documento único por tipo**: `DNI`, `CE`, `PASAPORTE`, `DOCUMENTO_UNICO`.
- Se documentaron formatos, normalización y unicidad por `(tipo_documento, numero_documento)`.
- Se actualizaron `README`, `AGENTS`, `docs/01` a `docs/05`.
- Se agregó el plan de implementación por rebanadas.

## Slice 0.5 — Diseño con Stitch

- Proyecto: **Gestor de Contactos — Editorial** (`projects/1388113553735167484`).
- Design system: `assets/0af0089c3c0145c98c28f7350d1a7bff`.
- 5 pantallas: login, lista, detalle, formulario y archivados.
- Screenshots en `docs/design/`:
  - `01-lista.png`
  - `02-login.png`
  - `03-detalle.png`
  - `04-formulario.png`
  - `05-archivados.png`
- Decisiones de diseño en `docs/06-diseno-ui.md`.
- Se descartó el proyecto previo “Gestor de Contactos Empresarial” (azul/material) por no coincidir con el brief editorial.

## Slice 1 — Esqueleto Spring Boot

### Archivos creados

- `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` — Maven Wrapper.
- `pom.xml` — Spring Boot 3.4.5, Java 21, web, Thymeleaf, Security, Data JPA, Validation, MySQL, jjwt 0.12.6, Bootstrap WebJar 5.3.3, H2 y tests.
- `ContactosApplication.java` — clase principal.
- `HomeController.java` — portada en `/`.
- `SecurityConfig.java` — **temporal**: permite todo y deshabilita CSRF; se reemplaza en Slice 3.
- `application.yml` — datasource, JPA `validate`, `schema.sql`, multipart, variables `CONTACTOS_*`.
- `application-test.yml` — H2 en memoria, `create-drop`, seed apagado.
- `schema.sql` — tabla `usuario` inicial.
- `docker-compose.yml` — MySQL 8.4 en `localhost:3308`.
- `index.html` — portada editorial cálida.
- `app.css` — tokens de color, tipografía y layout base.
- `ContactosApplicationTests` — contexto y `GET /` con HTTP 200.

### Verificación

- `.\mvnw.cmd test` → **1 test, 0 failures, BUILD SUCCESS**.
- `.\mvnw.cmd -q -DskipTests package` → **BUILD SUCCESS**.
- MySQL en Docker → contenedor `contactos-db` **healthy** en `localhost:3308`.
- Aplicación con perfil default → **HTTP 200** en `http://localhost:8080/`.
- Tabla `usuario` creada por `schema.sql`.
- Captura de la portada: `docs/design/06-portada-slice1.png`.

### Incidentes y correcciones

1. **Puerto 3306 ocupado** por un `mysqld` local. Se intentó 3307 y también estaba ocupado. Se usó **3308**; el MySQL local no se tocó.
2. **`DB_PASSWORD` global** del entorno (9 caracteres) pisaba el default `contactos_dev` y producía `Access denied`. Se prefijaron las variables del proyecto:
   - `CONTACTOS_DB_URL`
   - `CONTACTOS_DB_USER`
   - `CONTACTOS_DB_PASSWORD`
   - `CONTACTOS_JWT_SECRET`
   - `CONTACTOS_UPLOAD_DIR`
   - `CONTACTOS_COOKIE_SECURE`
   - `CONTACTOS_SEED_DEMO_DATA`
3. **H2 es test-scope**: el jar empaquetado no corre con perfil `test`. Es esperado; los tests usan H2 y la app real usa MySQL.

### Notas

- `SecurityConfig` es deliberadamente permisivo en este slice. **No debe quedar así en la entrega final**: Slice 3 lo reemplaza por JWT en cookie, CSRF y rutas protegidas.
- El `schema.sql` de este slice solo crea `usuario`; el esquema completo llega en Slice 2.
- El MySQL de Docker queda corriendo en 3308 para las próximas tandas.
- No se usaron datos reales.

## Slice 2 — Dominio, esquema y seed

**Commits:** `b3f474f` (modelo y esquema) + `6c71b64` (seed y documentación).

### Modelo

- Enums: `TipoDocumento` (`DNI`, `CE`, `PASAPORTE`, `DOCUMENTO_UNICO`), `TipoTelefono` (`CELULAR`, `FIJO`) y `TipoContacto` (`CLIENTE`, `PROVEEDOR`).
- `Persona` abstracta con `@Inheritance(JOINED)`, discriminador `tipo` y unicidad `(tipo_documento, numero_documento)`.
- `Cliente` con `preferencias`; `Proveedor` con `empresa` y `productos_servicios`.
- `Telefono` y `Correo` como hijos de `Persona`, con cascade y unicidad por persona.
- `Usuario` separado de `Persona`, con `token_version`.
- Repositorios: `UsuarioRepository` y `PersonaRepository`; este último incluye búsquedas por documento, archivados y `JpaSpecificationExecutor` para el Slice 5.

### Esquema

- `schema.sql` completo con 6 tablas: `usuario`, `persona`, `cliente`, `proveedor`, `telefono` y `correo`.
- Timestamps con `DATETIME(6)` para coincidir con el mapeo de `LocalDateTime` de Hibernate.
- Unique de documento, unique de teléfono/correo por persona y FKs con `ON DELETE CASCADE`.
- `data.sql` inserta el usuario demo de forma idempotente (`INSERT IGNORE`).
- Usuario demo: `admin@demo.local` / `Admin123!` (hash BCrypt strength 12 generado localmente).

### Seed

- `DemoDataSeeder` corre solo con `CONTACTOS_SEED_DEMO_DATA=true` y fuera del perfil `test`.
- Si ya hay contactos, no hace nada.
- Crea 6 contactos ficticios: 3 clientes y 3 proveedores.
- Incluye DNI y CE para demostrar el documento único por tipo.
- Un proveedor tiene celular y fijo; el resto, celular.
- Genera 6 avatares JPEG con iniciales en `uploads/`; no se meten binarios en el repositorio.
- Total verificado: 6 personas, 7 teléfonos, 6 correos, 6 fotos.

### Tests

- `ContactosApplicationTests` — contexto y `GET /` con HTTP 200.
- `PersonaRepositoryTest` — guarda un cliente con teléfono/correo y rechaza documento duplicado.
- Resultado: **3 tests, 0 failures, BUILD SUCCESS**.

### Verificación con MySQL

- Se reinició el volumen de Docker para que `schema.sql` cree las tablas nuevas.
- `docker compose up -d --wait db` → `contactos-db` **healthy** en `localhost:3308`.
- App con perfil default → **HTTP 200** en `http://localhost:8080/`.
- Hibernate `validate` pasó contra MySQL.
- Consultas verificadas:
  - `persona`: 6 (3 `CLIENTE`, 3 `PROVEEDOR`).
  - `telefono`: 7.
  - `correo`: 6.
  - `usuario`: 1.
- `uploads/`: 6 archivos `seed-*.jpg`.
- La app quedó detenida; MySQL sigue corriendo.

### Incidente

- El `usuario.creado_en` del Slice 1 era `DATETIME` sin precisión. Al agregar `LocalDateTime`, Hibernate espera `DATETIME(6)`. Como `CREATE TABLE IF NOT EXISTS` no altera una tabla existente, se reinició el volumen de Docker. En producción, un cambio así requiere migración.

## Slice 2.1 — Correo único global

**Decisión:** un correo pertenece a un solo contacto. Se descartó la casilla compartida entre dos contactos.

- `Correo` pasa a unique global sobre `direccion`.
- `schema.sql` usa `uk_correo_direccion`.
- Se agrega `CorreoRepository.existsByDireccionIgnoreCase`.
- Test `deberiaRechazarCorreoDuplicadoGlobalmente`.
- Se actualizaron `docs/01`, `docs/02`, `docs/03`, `docs/04`, `README` y `AGENTS`.
- Se reinició el volumen de Docker; `SHOW CREATE TABLE correo` confirma `UNIQUE KEY uk_correo_direccion (direccion)`.
- Verificación: 6 personas, 6 correos, 6 avatares, app HTTP 200.
- Consecuencia: si el negocio necesita una casilla compartida, se modela como dato de la empresa o lista de distribución, no como dos contactos con el mismo correo.

## Próximo paso

Slice 3: reemplazar `SecurityConfig` por JWT en cookie `HttpOnly`, CSRF, login/logout y rutas protegidas. El usuario demo ya existe en `data.sql`.
