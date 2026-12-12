# 07 — Avance de implementación

## Estado general

| Slice | Contenido | Estado | Commit |
|---|---|---|---|
| 0 | Documento único por tipo, reglas, decisiones y plan | Completado | `358b652` |
| 0.5 | Referencia visual con Stitch, 5 screenshots y `docs/06` | Completado | `ae7773d` |
| 1 | Esqueleto Spring Boot, MySQL, portada y test de contexto | Completado y aprobado | `872c406` |
| 2 | Dominio, esquema completo y seed | Completado y aprobado | `b3f474f` + `6c71b64` |
| 2.1 | Correo único global | Completado | `23aef73` |
| 3 | Login/logout con JWT en cookie y CSRF | Completado | `abaea1f` |
| 4 | Revocación con versión de token | Completado | `bbb4315` |
| 5 | Lista, búsqueda, filtros, paginación y detalle | Completado | `d081851` |
| 6 | Alta/edición, validadores y foto | Completado | `4daac83` |
| 7 | Archivar/restaurar | Completado | `7936c71` |
| 8 | Tests de integración y hardening | Completado | `e9b39b3` |
| 9 | Docker, despliegue y ZIP | Docker y ZIP completados; VPS pendiente de acceso | `8923e82` |

## Validación humana

- **Slice 1:** revisado y aprobado manualmente por Luis el **2026-12-11**. Autorizó continuar con el Slice 2. Commit verificado: `872c406`.
- **Slice 2:** revisado y aprobado manualmente por Luis el **2026-12-11**. Autorizó continuar con el Slice 3. En esa revisión se cuestionó la unicidad del correo y se aprobó el cambio a unique global (Slice 2.1).
- **Slice 3:** implementado con esa autorización. Login y logout verificados en navegador; el `SecurityConfig` temporal fue reemplazado por JWT en cookie y CSRF. Commit: `abaea1f`.
- **Slice 4:** autorizado por Luis el **2026-12-11** y completado. La versión de token invalida las sesiones anteriores y “Cerrar todas las sesiones” se verificó en navegador. Commit: `bbb4315`.
- **Slice 4 revisado:** aprobado manualmente por Luis el **2026-12-11**; autorizó continuar con el Slice 5.
- **Slice 5:** implementado con esa autorización. Lista, búsqueda, filtros, paginación, detalle y foto autenticada verificados en navegador. Commit: `d081851`.
- **Slice 5 revisado:** aprobado manualmente por Luis el **2026-12-11**; autorizó continuar con el Slice 6.
- **Slice 6:** implementado con esa autorización. Alta de cliente/proveedor con foto, edición sin cambiar el tipo, validadores de documento/teléfono y errores de negocio verificados en navegador. Commit: `4daac83`.
- **Slice 7:** implementado tras la autorización para continuar. Archivar/restaurar, listado de archivados, bloqueo de edición y conservación de documento/correo verificados en navegador. Commit: `7936c71`.
- **Slice 8:** implementado con la autorización para continuar. Matriz de integración completa, tests de uploads y seguridad, página de error propia y cabeceras de hardening verificadas. Commit: `e9b39b3`.
- **Slice 9:** Docker y ZIP implementados con la autorización para continuar. La demo en VPS quedó pendiente: no había DNS, SSH ni credenciales de Easypanel. Commit: `8923e82`.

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
- `application.properties` — datasource, JPA `validate`, `schema.sql`, multipart, variables `CONTACTOS_*`.
- `application-test.properties` — H2 en memoria, `create-drop`, seed apagado.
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

## Slice 3 — Login con JWT en cookie y CSRF

### Implementación

- `SecurityConfig`: reemplaza la configuración temporal por:
  - sesiones `STATELESS`;
  - JWT en cookie `access_token` (`HttpOnly`, `SameSite=Lax`, 7 días, `Secure` según perfil);
  - CSRF con `CookieCsrfTokenRepository` (`XSRF-TOKEN`) y hidden input de Thymeleaf;
  - rutas públicas: `/login`, `/css/**`, `/js/**`, `/webjars/**`, `/error`, `/favicon.ico`;
  - todo lo demás autenticado;
  - CSP, `X-Frame-Options: DENY` y `Referrer-Policy`.
- `JwtService`: HS256 con `CONTACTOS_JWT_SECRET` (base64 de 32+ bytes), expiración 7 días y ventana de renovación.
- `JwtCookieService`: crea, extrae y limpia la cookie.
- `JwtAuthenticationFilter`: lee la cookie, valida el token, carga el usuario y renueva la cookie si está cerca de expirar.
- `JwtLoginSuccessHandler`: genera el token al iniciar sesión y setea la cookie.
- `UsuarioDetailsService`: carga el usuario por email desde `UsuarioRepository`.
- `LoginController` + `login.html`: pantalla editorial cálida con email/contraseña, error genérico, aviso de logout y credenciales demo.
- `index.html`: muestra el email autenticado y el botón “Salir” (POST con CSRF).
- `PasswordEncoder`: BCrypt strength 12.

### Verificación

- `.\mvnw.cmd test` → **6 tests, 0 failures, BUILD SUCCESS**.
  - 3 tests de contexto/login (`ContactosApplicationTests`).
  - 3 tests de repositorio (`PersonaRepositoryTest`).
- Login real en navegador con `admin@demo.local` / `Admin123!` → redirige a `/` y muestra el email.
- Logout real → vuelve a `/login?logout` con “Sesión cerrada.”.
- Cookie `access_token` `HttpOnly` y `SameSite=Lax`.
- CSRF: formulario de login con hidden `_csrf`; POST sin token rechazado.
- Capturas:
  - `docs/design/07-login-slice3.png`
  - `docs/design/08-home-slice3.png`
- La app quedó detenida; MySQL sigue corriendo.

### Incidente

En el test de login, el valor de la cookie CSRF no es el mismo que el hidden input: Spring Security usa un token enmascarado en el formulario. El test toma el `_csrf` del HTML renderizado y la cookie `XSRF-TOKEN`; con eso el POST pasa.

## Slice 4 — Revocación con versión de token

### Implementación

- `JwtService.generarToken(email, version)` incluye el claim `ver`.
- `JwtService.esValido(token, userDetails, version)` compara el claim con la versión actual.
- `JwtLoginSuccessHandler` carga el usuario y firma el token con su `tokenVersion`.
- `JwtAuthenticationFilter` carga el usuario, compara la versión y renueva la cookie con la versión vigente.
- `SesionController` expone `POST /sesiones/cerrar-todas`:
  - incrementa `tokenVersion`;
  - guarda el usuario;
  - limpia la cookie;
  - redirige a `/login?sesionesCerradas`.
- `index.html` agrega el botón “Cerrar todas las sesiones” con POST y CSRF.
- `login.html` muestra “Cerraste todas las sesiones. Volvé a entrar.”.

### Verificación

- `.\mvnw.cmd test` → **7 tests, 0 failures, BUILD SUCCESS**.
- Test nuevo: `deberiaRechazarTokenViejoTrasCerrarTodasLasSesiones`.
  - Login, cierre de todas las sesiones, token viejo rechazado y login nuevo válido.
- Verificación real en navegador: login → “Cerrar todas las sesiones” → `/login?sesionesCerradas`.
- Captura: `docs/design/09-cierre-sesiones.png`.
- La app quedó detenida; MySQL sigue corriendo.

### Commit

- `bbb4315` — `feat: add token version revocation`.

## Slice 5 — Lista, búsqueda y detalle

### Implementación

- `ContactoController`:
  - `GET /contactos` con `q`, `tipo`, `archivados` y `page`.
  - `GET /contactos/{id}` para el detalle.
- `ContactoService` de solo lectura:
  - `Specification` con subconsultas `EXISTS` para buscar por teléfono y correo sin duplicar filas.
  - Filtros por tipo (`CLIENTE`/`PROVEEDOR`) y archivados.
  - Paginación de 10, orden por apellidos y nombres.
  - `Hibernate.initialize` de teléfonos y correos dentro de la transacción, porque `open-in-view=false`.
- `FotoController`: sirve `/contactos/{id}/foto` solo a usuarios autenticados, valida path traversal y usa caché privada.
- Fragments de layout (`head`, navbar, footer) y pantallas:
  - `contactos/lista.html`: buscador, chips, toggle de archivados, tabla ledger, badges, acciones y paginación.
  - `contactos/detalle.html`: foto, información, teléfonos, correos, perfil de cliente/proveedor y banner de archivado.
- El login redirige a `/contactos`.
- Editar/Archivar/Restaurar quedan deshabilitados con aviso hasta Slice 6/7.

### Verificación

- `.\mvnw.cmd test` → **8 tests, 0 failures, BUILD SUCCESS**.
  - 5 tests de seguridad/login/lista (`ContactosApplicationTests`).
  - 3 tests de repositorio (`PersonaRepositoryTest`).
- Navegador con los 6 contactos del seed:
  - lista con 6 contactos y fotos;
  - búsqueda `maria` → 1;
  - búsqueda por teléfono `900000004` → 1;
  - búsqueda por correo `ana.salazar` → 1;
  - filtro Proveedores → 3;
  - archivados → 0 con estado vacío específico;
  - detalle con foto 400×400 y datos completos.
- Capturas:
  - `docs/design/10-lista-contactos.png`
  - `docs/design/11-detalle-contacto.png`
- App detenida; MySQL sigue corriendo.

### Commit

- `d081851` — `feat: list, search and view contacts`.

## Slice 6 — Alta y edición de contactos

### Implementación

- `ContactoForm`, `TelefonoForm` y `CorreoForm`:
  - 10 filas de teléfono y 10 de correo; el servicio ignora las vacías.
  - Validación de clase con `@DocumentoValido` y `@AtLeastOneContactMethod`.
  - `@TelefonoPeruano` por fila; las filas vacías son válidas.
- `DocumentoValidator` y `TelefonoValidator` replican las reglas de `docs/02` y normalizan antes de guardar.
- `ContactoService.crear` y `editar`:
  - normalizan nombres, documento, teléfonos y correos;
  - rechazan documento duplicado y correo duplicado global, incluso contra archivados;
  - exigen al menos un teléfono o un correo;
  - la foto es obligatoria al crear y opcional al editar;
  - la edición no cambia el tipo de contacto ni permite editar un archivado;
  - si falla la persistencia, se borra la foto nueva subida.
- `FotoStorageService`:
  - valida tamaño (2 MB), content type, contenido real con `ImageIO` y dimensiones (200×200 a 4000×4000);
  - re-codifica a JPEG con fondo blanco y nombre UUID;
  - `resolver` bloquea path traversal; `eliminar` limpia la foto anterior al reemplazarla.
- `MultipartConfig`: registra `MultipartFilter` antes de Spring Security para que el CSRF del formulario `multipart/form-data` esté disponible.
- `ContactoController`: `GET/POST /contactos/nuevo`, `GET/POST /contactos/{id}/editar`, `BindingResult`, mensajes flash y captura de `ReglaNegocioException`.
- `contactos/formulario.html`: secciones de identidad, contacto y perfil; selector de tipo solo al crear; foto actual al editar; errores por campo y globales.
- `contactos-form.js`: muestra/oculta el perfil según el tipo y revela filas extra de teléfono/correo sin frameworks.
- Lista y detalle: “Nuevo contacto” y “Editar” habilitados; mensajes de éxito y error.

### Verificación

- `.\mvnw.cmd test` → **20 tests, 0 failures, BUILD SUCCESS**.
  - `ContactosApplicationTests`: 5 tests de seguridad/login/lista.
  - `PersonaRepositoryTest`: 3 tests de persistencia y unicidad.
  - `DocumentoValidatorTest`: 5 tests.
  - `TelefonoValidatorTest`: 7 tests.
- Navegador:
  - formulario vacío → errores de nombres, apellidos, documento y medio de contacto;
  - alta de cliente con foto JPG, teléfono y correo → detalle con foto 400×400 y flash “Contacto creado.”;
  - edición: se agregó un fijo, se cambió el apellido y las preferencias → “Contacto actualizado.”;
  - correo ya usado → “Ese correo ya está asignado a otro contacto.” sin perder los datos del formulario;
  - la foto se re-codificó y el formulario envió `_csrf` con `multipart/form-data`.
- Capturas:
  - `docs/design/12-formulario-edicion.png`
  - `docs/design/13-detalle-creado.png`
  - `docs/design/14-lista-slice6.png`
- App detenida; MySQL sigue corriendo. El contacto de prueba y su foto se eliminaron al terminar; la base quedó con los 6 contactos del seed (7 teléfonos, 6 correos, 6 fotos).

### Commit

- `4daac83` — `feat: create and edit contacts with photo upload`.

## Slice 7 — Archivar y restaurar contactos

### Implementación

- `ContactoService.archivar` setea `archivado_en`; `restaurar` lo limpia. Son idempotentes y devuelven 404 si el contacto no existe.
- `POST /contactos/{id}/archivar` y `POST /contactos/{id}/restaurar` en `ContactoController`, con flash “Contacto archivado.” y “Contacto restaurado.”.
- `detalle.html`:
  - botón “Archivar” o “Restaurar” como formulario POST con CSRF;
  - banner de archivado con el aviso de documento/correo reservados;
  - fila “Archivado” con la fecha;
  - “Editar” deshabilitado para archivados.
- `lista.html`: acciones “Archivar” y “Restaurar” habilitadas; los archivados se ven en el toggle “Ver archivados”.
- `Persona.getArchivadoEnTexto` para mostrar la fecha con el mismo formato que creado/actualizado.
- Estilos `.inline-form` y `.action-button` para que los formularios de acción se vean como enlaces sin romper el layout.
- El documento y el correo siguen únicos: las validaciones de alta ya consultan también los archivados.

### Verificación

- `.\mvnw.cmd test` → **21 tests, 0 failures, BUILD SUCCESS**.
  - `deberiaArchivarYRestaurarContacto` cubre archivar, exclusión de la lista principal, aparición en archivados, bloqueo de edición, restauración y vuelta a la lista.
  - El test usa el token CSRF real del formulario y el cookie `XSRF-TOKEN`, no un token de prueba.
- Navegador con el contacto ficticio Carlos Alberto Mendoza Vargas:
  - archivar desde el detalle → redirección a `/contactos`, flash “Contacto archivado.” y contacto fuera de la lista;
  - `/contactos?archivados=true` → contacto visible y reversible;
  - detalle archivado → banner, badge, fecha de archivado y “Editar” deshabilitado;
  - restaurar → vuelve al detalle con “Contacto restaurado.”, sin banner, con “Editar” habilitado;
  - la lista principal vuelve a mostrar los 6 contactos.
- Capturas:
  - `docs/design/15-archivados-slice7.png`
  - `docs/design/16-detalle-archivado.png`
- App detenida; MySQL sigue corriendo. La base quedó con 6 contactos y 0 archivados.

### Commit

- `7936c71` — `feat: archive and restore contacts`.

## Slice 8 — Tests de integración y hardening

### Tests

- `ContactosApplicationTests` suma la matriz que faltaba:
  - `deberiaRechazarDocumentoDuplicadoDesdeFormulario`;
  - `deberiaPermitirMismoNumeroEnTiposDistintos` (DNI y pasaporte con el mismo número);
  - `deberiaRechazarTelefonoInvalidoDesdeFormulario`;
  - `deberiaRechazarContactoSinMedioDeContactoDesdeFormulario`;
  - `deberiaRechazarCorreoDuplicadoDesdeFormulario`.
- Tests de seguridad:
  - `deberiaRechazarPostSinCsrf` → 403 sin token;
  - `deberiaEnviarCabecerasDeSeguridad` → CSP, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`, `X-Robots-Tag`, `Permissions-Policy`, `Cache-Control` y meta `noindex`;
  - `deberiaCrearCookieDeSesionSegura` → `HttpOnly`, `SameSite=Lax`, `Path=/`;
  - `deberiaMostrarError404SinDetalles` → 404 con página propia y sin excepción.
- `FotoStorageServiceTest` cubre JPEG válido, PNG re-codificado, imagen menor a 200×200, contenido que no es imagen, archivo mayor a 2 MB y path traversal.
- `@BeforeEach` limpia los contactos de H2 para que el orden de los tests no importe.
- Los tests multipart usan un JPEG de 200×200 generado en memoria y el token CSRF real, no el postprocessor `csrf()` de Spring Security.
- `MultipartConfig` queda con `@Profile("!test")`: MockMvc ya simula el multipart y el `MultipartFilter` del contenedor se prueba en la app real (Slice 6).

### Hardening

- `templates/error.html`: página propia para 404/403/500, con mensaje genérico y sin datos internos.
- `X-Robots-Tag: noindex, nofollow` en `SecurityConfig`; además, meta `robots` en layout, login, portada y error.
- `Permissions-Policy: camera=(), microphone=(), geolocation=()`.
- `server.error.include-message=never`, `include-stacktrace=never`, `include-exception=false` e `include-binding-errors=never`.
- No se agregaron rate limiting, refresh tokens, S3 ni CORS; siguen en mejoras futuras.

### Verificación

- `.\mvnw.cmd test` → **36 tests, 0 failures, BUILD SUCCESS**.
  - `ContactosApplicationTests`: 15.
  - `PersonaRepositoryTest`: 3.
  - `FotoStorageServiceTest`: 6.
  - `DocumentoValidatorTest`: 5.
  - `TelefonoValidatorTest`: 7.
- `.\mvnw.cmd -q -DskipTests package` → OK.
- Navegador: `/contactos/999999` devuelve 404 con la página propia; headers verificados con `Invoke-WebRequest`; meta `noindex` presente.
- Captura: `docs/design/17-error-404.png`.
- App detenida; MySQL sigue corriendo. La base local conserva los 6 contactos del seed y un contacto preexistente de la revisión manual; no se modificó.

### Commit

- `e9b39b3` — `test: complete contact integration matrix and harden responses`.

## Slice 9 — Docker y ZIP

### Implementación

- `Dockerfile` multi-stage:
  - build con Maven 3.9 + JDK 21;
  - runtime JRE 21, usuario `appuser` UID 1001;
  - `curl` para healthcheck;
  - `JAVA_OPTS="-Xms128m -Xmx384m"`;
  - `/app/uploads` preparado para volumen.
- `.dockerignore` excluye `.git`, `target`, `uploads`, `.env`, docs y el enunciado.
- `docker-compose.yml`:
  - `db` con MySQL 8.4, healthcheck y volumen `mysql_data`;
  - `app` con build local, `depends_on` healthy, puerto 8080, volumen `uploads_data` y healthcheck propio;
  - variables desde `.env`; `CONTACTOS_JWT_SECRET` es obligatorio.
- `application-prod.properties`: cache de Thymeleaf, sin `format_sql` y cookie `Secure` por defecto.
- `.env.example` documenta `CONTACTOS_DB_NAME`, `CONTACTOS_DB_ROOT_PASSWORD` y el perfil `prod`.
- ZIP generado desde el commit final con `git archive`; excluye `.git`, `.env`, `uploads` y `target`.

### Verificación

- `docker compose up -d --build app` → imagen construida, MySQL y app **healthy**.
- Login en `http://localhost:8080` con el usuario demo.
- Listado con 7 contactos y fotos servidas desde el volumen copiado.
- Alta de un contacto con foto dentro del contenedor: la imagen se guardó en `/app/uploads` y se vio en el detalle.
- Contenedor corriendo como usuario no root.
- `docker compose config --quiet` → OK.
- `.\mvnw.cmd test` → **36 tests, 0 failures**; package OK.
- ZIP de 7,7 MB y 131 entradas, generado con `git archive`; descomprimido en una carpeta limpia y `.\mvnw.cmd test` desde ahí → **36 tests, 0 failures**.
- No se desplegó en VPS: `contactos.terandigital.com` no resolvía y no había credenciales/acceso SSH. No se inventó el resultado.

### Commit

- `8923e82` — `feat: containerize app and prepare delivery package`.

## Corrección post-Slice 9 — CSRF en la demo

La demo rechazaba con 403 el cambio de foto y el logout. El diagnóstico mostró que la cookie `XSRF-TOKEN` cambiaba en cada request: `JwtAuthenticationFilter` seteaba la autenticación y `SessionManagementFilter` la trataba como un login nuevo, ejecutando `CsrfAuthenticationStrategy`.

**Corrección:**

- `SecurityConfig` configura `RequestAttributeSecurityContextRepository`.
- `JwtAuthenticationFilter` guarda el `SecurityContext` en ese repositorio después de autenticar.
- Test nuevo: `deberiaMantenerElTokenCsrfEntreRequests`.
- Verificación local: el hash de `XSRF-TOKEN` queda igual entre GETs; logout devuelve 302 a `/login?logout`.

**Commit:** `c193efc` — `fix: keep csrf token stable across jwt requests`.

La VPS debe redeployar este commit desde GitHub para tomar la corrección.

## Próximo paso

Cierre: revisar el ZIP y, si hay acceso al VPS, completar el despliegue y la verificación post-deploy de `docs/05`.
