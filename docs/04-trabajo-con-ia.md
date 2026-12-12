# 04 — Trabajo con IA

## Herramienta y método

- Agente: OpenCode con un agente de código, guiado por [`AGENTS.md`](../AGENTS.md).
- Enfoque: definir alcance y reglas **antes** de escribir código; implementar en tandas pequeñas; revisar cada diff; ejecutar tests y build; verificar a mano los flujos críticos.
- El autor no acepta código que no pueda explicar. Si una propuesta no se entiende, se frena, se discute y se simplifica.

## Bitácora real

### 1. Lectura del enunciado y alcance

El enunciado pide un CRUD de contactos, reglas de negocio, sesión persistente, seguridad, monolito con base de datos, trabajo con agentes y Git. La evaluación prioriza criterio, no cantidad de código.

Decisiones iniciales del autor:

- Modelar `Persona` con `Cliente` y `Proveedor` como subtipos.
- CRUD de personas.
- Reglas: DNI único (luego generalizado a documento único por tipo), celular de 9 dígitos que empieza con 9, al menos un medio de contacto, uno o más teléfonos/correos.
- JWT, BCrypt, MySQL, Thymeleaf.

### 2. Investigación del teléfono fijo

El agente investigó el plan de numeración peruano y propuso:

- Lima/Callao: 7 dígitos, código de área 1; nacional `01` + 7 = 9.
- Provincias: 6 dígitos, código de área de 2 dígitos; nacional `0` + área + 6 = 9.
- Abonados fijos urbanos y rurales: empiezan con 2–8; el 9 es celular.
- Normalizar `+51`/`0051`, espacios, guiones y paréntesis.
- Validar el código de área contra un `Set` oficial, no con un regex gigante.

El autor revisó y aceptó. Queda documentado en `docs/02`.

### 3. Corrección de JWT para Thymeleaf

El autor conocía JWT en Angular: el frontend guarda el token y un interceptor lo manda en `Authorization: Bearer`. El agente explicó que en Thymeleaf no hay interceptor y el servidor no recibe `localStorage`; la solución natural es una cookie `HttpOnly` con el mismo JWT. El filtro valida firma, expiración y claims.

Consecuencia: se agrega CSRF, porque la cookie viaja automáticamente. El autor aceptó y entendió el tradeoff.

### 4. CORS: propuesta del autor, corrección del agente

El autor propuso implementar CORS como parte de la seguridad. El agente explicó que CORS no protege: es un mecanismo del navegador para permitir orígenes cruzados. En un monolito mismo origen no aporta y un `allowedOrigins("*")` abre la API.

Decisión: no se configura CORS; se documenta el porqué y qué se haría si existiera un frontend separado. Es un ejemplo de propuesta del autor que se descartó con argumento técnico.

### 5. BCrypt vs SHA-256

El autor preguntó por qué BCrypt strength 12 y no SHA-256. El agente explicó:

- SHA-256 es rápido; un GPU prueba muchísimos hashes por segundo.
- BCrypt es lento a propósito, con salt y costo configurable.
- Strength 12 es el equilibrio; 10 es el default, 14 puede ser DoS sin rate limiting.
- BCrypt trunca a 72 bytes; se valida ese máximo.
- “BCrypt + SHA-256” solo tendría sentido como pre-hash para sortear el límite; no hace falta.

El autor lo entendió y lo va a poder defender.

### 6. Borrado lógico

El autor quería aprender borrado lógico, pero no si era muy complejo. El agente explicó:

- Una columna `archivado_en`; borrar = setear fecha; restaurar = null.
- La lista normal excluye archivados; un toggle “Ver archivados” los muestra.
- El documento sigue único; un archivado bloquea la creación de otro con el mismo tipo + número y el error sugiere restaurar.
- No hace falta papelera separada ni purga.

El autor eligió la versión simple.

### 7. Revocación de tokens

El autor preguntó si la revocación se había implementado en los proyectos anteriores. El agente revisó el código:

- Registro-Colegio: access + refresh, sin versión; logout borra `localStorage`.
- Tienda: access + refresh, `isEnabled`, sin versión; logout borra `localStorage`.
- Depósito: `token_version` + claim `ver`; el filtro y el refresh comparan; la versión sube al cambiar clave o desactivar.

Conclusión: JWT no revoca internamente. En Depósito ya se usó el patrón; en Contactos se extiende con “Cerrar todas las sesiones”. El autor lo aprobó.

### 8. Seed de datos

El autor pidió varios contactos ficticios, incluso para el ZIP, “aunque sea sin foto”. El agente corrigió: el enunciado exige foto en cada contacto; sembrar sin foto rompe la regla. Se generan avatares simples (iniciales + color) al arrancar, se guardan en uploads y el seed respeta la regla. El seed corre solo si la base está vacía y se apaga con `CONTACTOS_SEED_DEMO_DATA=false`.

### 9. Documento único por tipo

El autor pidió admitir otro documento además del DNI. El agente propuso un solo documento por contacto con tipo (`DNI`, `CE`, `PASAPORTE`, `DOCUMENTO_UNICO`) y unicidad por `(tipo, número)`. Se descartaron DNI obligatorio, DNI + documento adicional y una tabla de múltiples documentos. El seed incluye un contacto con CE para demostrar el caso.

### 10. Stitch como referencia de diseño

El autor pidió usar Stitch por MCP. El agente autenticó el servidor, revisó un proyecto previo azul/material y lo descartó por no coincidir con el brief editorial cálido. Se creó un proyecto nuevo, se generaron 5 pantallas (login, lista, detalle, formulario y archivados) y se descargaron los screenshots a `docs/design/`. La implementación será Thymeleaf + Bootstrap + CSS propio; no se copia el HTML generado.

### 11. Cierre de alcance

El autor decidió no agregar dashboard ni CSV. El foco queda en CRUD, búsqueda, filtros, paginación, subtipos, documento único, borrado lógico, 6 tests y demo. Las ideas descartadas quedan en “mejoras futuras”.

### 12. Modelo, seed y validación humana (Slice 2)

El autor revisó y aprobó manualmente el Slice 1 y autorizó continuar con el Slice 2. Se implementaron las entidades `Persona`, `Cliente`, `Proveedor`, `Telefono`, `Correo` y `Usuario`, los enums de documento/teléfono/tipo de contacto, los repositorios y el esquema completo. La validación de Hibernate exigió `DATETIME(6)` y se reinició el volumen de Docker para recrear las tablas. Se agregó `PersonaRepositoryTest` para persistencia y documento duplicado. El seed generó 6 contactos ficticios y 6 avatares; se verificó contra MySQL en 3308: 6 personas (3/3), 7 teléfonos, 6 correos, 1 usuario.

### 13. Correo único global y validación humana (Slice 2.1)

El autor preguntó por qué dos contactos podían compartir un correo. El agente explicó el tradeoff: unique por persona permite casillas compartidas, pero unique global es más simple y evita ambigüedad. El autor confirmó **unique global**. Se cambió `@UniqueConstraint` a `direccion`, `schema.sql` a `uk_correo_direccion`, se agregó `CorreoRepository` y un test de duplicado global. También quedó documentado que el autor **supervisó y aprobó el Slice 2** y **autorizó el Slice 3**.

### 14. Login con JWT en cookie y CSRF (Slice 3)

Se reemplazó el `SecurityConfig` temporal por una configuración stateless: JWT en cookie `HttpOnly`, CSRF con `CookieCsrfTokenRepository`, CSP, login con `formLogin` y logout con limpieza de cookie. Se agregaron `JwtService`, `JwtCookieService`, `JwtAuthenticationFilter`, `JwtLoginSuccessHandler`, `UsuarioDetailsService` y la pantalla `login.html`. Se verificó login/logout real en navegador y 6 tests pasando. En el test de login apareció un detalle: el `_csrf` del formulario es un token enmascarado distinto del valor crudo de la cookie; se toma del HTML renderizado.

### 15. Revocación con versión de token (Slice 4)

El autor autorizó el Slice 4. Se agregó el claim `ver` al JWT, el filtro compara la versión del token con `usuario.tokenVersion`, el login firma con la versión vigente y `POST /sesiones/cerrar-todas` incrementa la versión y limpia la cookie. El test `deberiaRechazarTokenViejoTrasCerrarTodasLasSesiones` confirma que el token viejo deja de autenticar y que un login nuevo funciona. Se verificó también en navegador: el botón “Cerrar todas las sesiones” redirige a `/login?sesionesCerradas`. Total: 7 tests pasando.

### 16. Lectura de contactos (Slice 5)

El autor revisó y aprobó el Slice 4 y autorizó el Slice 5. Se agregó la lista con búsqueda, filtros, paginación y detalle. La búsqueda usa `Specification` con subconsultas `EXISTS` para teléfono y correo, evitando duplicados por joins. Las colecciones se inicializan con `Hibernate.initialize` dentro de la transacción de solo lectura porque `open-in-view=false`. La foto se sirve por un controller autenticado con validación de path traversal. Se verificó en navegador: 6 contactos, búsqueda por nombre/teléfono/correo, filtro por tipo, archivados vacío y detalle con foto 400×400. Total: 8 tests pasando.

### 17. Alta y edición con foto (Slice 6)

El autor revisó y aprobó el Slice 5 y autorizó el Slice 6. Se agregó el formulario de alta/edición con 10 filas de teléfono y 10 de correo, validadores de clase (`@DocumentoValido`, `@AtLeastOneContactMethod`), validadores por fila (`@TelefonoPeruano`) y `ContactoService.crear/editar` con normalización, unicidad y reglas de subtipo. La foto se valida por tamaño, tipo declarado, contenido real y dimensiones; se re-codifica a JPEG y se guarda con UUID. Al reemplazarla, se borra la anterior; si falla la persistencia, se borra la nueva.

Apareció un problema real: el POST multipart devolvía 403 porque Spring Security validaba el CSRF antes de parsear el cuerpo. Se registró `MultipartFilter` antes de la cadena de seguridad (`MultipartConfig`) y se verificó en navegador. También se corrigió que las anotaciones `@Pattern` de nombres/apellidos rechazaban los campos vacíos antes de que actuara `@NotBlank`; ahora el patrón acepta vacío y el mensaje de obligatoriedad es el correcto.

Verificación en navegador: errores por formulario vacío, alta de cliente con foto 400×400, edición con un fijo nuevo, rechazo de correo duplicado sin perder datos y capturas `12` a `14`. Total: 20 tests pasando.

### 18. Archivar y restaurar (Slice 7)

Se habilitó el borrado lógico. `ContactoService.archivar` setea `archivado_en` y `restaurar` lo limpia; ambos son idempotentes. La lista principal excluye archivados y el toggle “Ver archivados” los muestra. El detalle muestra banner, badge y fecha de archivado, bloquea “Editar” y ofrece “Restaurar”. Las acciones son formularios POST con CSRF, no enlaces GET, para que no se disparen por prefetch ni por un enlace accidental.

El test `deberiaArchivarYRestaurarContacto` usa el token CSRF real renderizado y el cookie `XSRF-TOKEN`; en el camino apareció que el postprocessor `csrf()` de Spring Security dejaba un estado que rompía el test siguiente, así que se prefirió el flujo real de formulario. Total: 21 tests pasando. La verificación en navegador confirmó archivar, listar archivados, bloquear edición y restaurar.

### 19. Tests de integración y hardening (Slice 8)

Se cerró la matriz de `docs/02` con tests de formulario: documento duplicado, mismo número en DNI y pasaporte, teléfono inválido, contacto sin medio y correo duplicado. Los POST multipart usan un JPEG de 200×200 generado en memoria y el token CSRF real. También se agregaron tests de CSRF ausente, cabeceras, cookie de sesión, error 404 y `FotoStorageServiceTest` para tamaño, dimensiones, contenido real y path traversal.

Aparecieron dos detalles de test: `MultipartFilter` no puede resolver las partes mockeadas de MockMvc y dejaba la foto en null; se excluye en el perfil `test`, ya que en producción el contenedor hace el parseo real. Y MockMvc no hace el dispatch de error del contenedor: el 404 real devuelve el status sin body, así que la página se prueba llamando a `/error` con `Accept: text/html` y los atributos de error.

Hardening: página `error.html`, `X-Robots-Tag`, meta `noindex`, `Permissions-Policy` y errores explícitos sin mensaje/excepción/stack trace. Total: 36 tests pasando. La página 404 se verificó en navegador y las cabeceras con `Invoke-WebRequest`.

### 20. Docker y ZIP (Slice 9)

Se agregó un Dockerfile multi-stage: Maven + JDK 21 para el build y JRE 21 con usuario no root para runtime, `curl` para el healthcheck y límite de JVM. El compose ahora levanta `db` y `app`, espera el healthcheck de MySQL, monta `mysql_data` y `uploads_data`, y toma las variables de `.env`; `CONTACTOS_JWT_SECRET` es obligatorio.

La imagen se construyó y se levantó localmente. MySQL y la app quedaron healthy; verifiqué login, listado con fotos, alta con foto y que el archivo quedara en `/app/uploads`. El contenedor corre como `appuser` UID 1001. También copié las fotos existentes al volumen local para ver la demo completa, sin tocar el repositorio.

El ZIP se genera con `git archive` desde el commit final, así que no incluye `.git`, `.env`, `uploads` ni `target`. Se descomprime en una carpeta limpia y se ejecuta la suite desde ahí.

No se desplegó en el VPS: el dominio no resolvía y no había acceso SSH ni credenciales de Easypanel en el entorno. Quedó documentado en `docs/05` con la lista de verificación pendiente; no se inventó un resultado de deploy.

### 21. Corrección de CSRF en producción

La demo en VPS devolvía 403 al cambiar una foto y al cerrar sesión. Se reprodujo en el navegador y se midió que el hash de `XSRF-TOKEN` cambiaba en cada GET. La causa era que `JwtAuthenticationFilter` seteaba la autenticación en cada request y `SessionManagementFilter` la interpretaba como un login nuevo, ejecutando `CsrfAuthenticationStrategy`. La página quedaba con un hidden token y la respuesta con otra cookie.

Se configuró `RequestAttributeSecurityContextRepository` en `SecurityConfig` y el filtro JWT guarda ahí el `SecurityContext` después de autenticar. El token CSRF deja de rotar en cada request. Se agregó `deberiaMantenerElTokenCsrfEntreRequests`; la suite pasó a 37 tests. En local, el hash quedó estable y el logout respondió 302 a `/login?logout`. Queda pendiente redeployar el commit en la VPS.

## Qué propuso el agente y qué se corrigió o descartó

| Propuesta | Resultado |
|---|---|
| JWT en `localStorage` | Descartada; se usa cookie `HttpOnly` por Thymeleaf. |
| CORS | Descartado; no aplica en mismo origen. |
| `ddl-auto=update` | Descartado; `schema.sql` + `validate`. |
| Borrado físico | Descartado; el autor quiso aprender borrado lógico. |
| Dashboard/CSV | Descartados por alcance. |
| Seed sin foto | Corregido; avatares generados. |
| Papelera con purga | Simplificada a `archivado_en` + toggle. |
| SHA-256 para contraseñas | Descartado; BCrypt 12. |
| Roles y registro público | Descartados; usuario semilla. |
| DNI obligatorio | Reemplazado por documento con tipo (DNI/CE/pasaporte/documento único) a pedido del autor. |
| Copiar el HTML de Stitch | Descartado; se reconstruye en Thymeleaf + Bootstrap + CSS propio. |
| Variables `DB_*` genéricas | Se prefijaron con `CONTACTOS_` porque una `DB_PASSWORD` global del entorno pisaba el default. |
| Correo único por contacto | Cambiado a único global por decisión del autor: un correo pertenece a un solo contacto. |

## Cómo se verifica

### Automático

```bash
mvn test
mvn -q -DskipTests package
```

### Manual

- [ ] Login con credenciales demo.
- [ ] Acceso a `/contactos` sin sesión redirige al login.
- [ ] Crear cliente con foto, teléfono y correo.
- [ ] Crear proveedor con empresa y productos.
- [ ] Documento duplicado (mismo tipo y número) rechazado.
- [ ] Mismo número en DNI y pasaporte permitido.
- [ ] Celular inválido rechazado.
- [ ] Fijo de Lima de 7 dígitos normalizado.
- [ ] Fijo de provincia sin área rechazado.
- [ ] Contacto sin teléfono ni correo rechazado.
- [ ] Foto PDF renombrada rechazada.
- [ ] Foto de 3 MB rechazada.
- [ ] Buscar por nombre, número de documento, teléfono y correo.
- [ ] Filtrar por tipo y paginar.
- [ ] Archivar, ver archivados, restaurar.
- [ ] Editar un archivado bloqueado.
- [ ] “Cerrar todas las sesiones” invalida el token anterior.
- [ ] Logout vuelve al login.
- [ ] 404 y 500 sin stack trace.

## Prompts representativos

- “Primero el enunciado: armemos alcance, reglas y decisiones antes de codear.”
- “¿Por qué BCrypt strength 12 y no SHA-256?”
- “En Angular el JWT va en el header; acá cómo funciona con Thymeleaf?”
- “CORS no lo veo como protección; explicame si aplica.”
- “El borrado lógico no lo hice nunca; si no es complejo, lo hacemos.”
- “¿En Registro, Tienda y Depósito implementamos revocación o lo hace JWT?”
- “Para el ZIP, sembremos contactos ficticios; si no tienen foto, generemos avatares.”
- “El cliente podría tener otro documento aparte de DNI; sería documento único.”
- “Usá Stitch como referencia de diseño y documentá la herramienta.”

## Lecciones

1. JWT no revoca por sí solo; la expiración no es lo mismo que logout.
2. CORS no es una medida de seguridad; es una relajación del navegador.
3. El borrado lógico choca con la unicidad del documento; hay que decidir y documentar.
4. BCrypt es lento a propósito; SHA-256 no sirve para contraseñas.
5. En Thymeleaf, la protección de vistas es del servidor, no del template.
6. Un extra bien elegido (revocación, tests, seed) vale más que muchas pantallas.
7. El documento único por tipo es más flexible que el DNI obligatorio y no complica la unicidad.
8. Stitch sirve para explorar el diseño, no para copiar código: el HTML generado trae CDNs y markup que no se defiende.
9. Las variables de entorno genéricas (`DB_PASSWORD`) pueden estar seteadas globalmente y pisar los defaults; prefijarlas con el nombre del proyecto evita sorpresas.
10. Un correo compartido es un caso real, pero en esta app se decidió unique global; una casilla compartida se modela aparte.
11. En Spring Security 6 el token CSRF del formulario es enmascarado; no coincide con el valor crudo de la cookie `XSRF-TOKEN`.
12. La versión de token debe compararse en cada request; el cierre de todas las sesiones es una acción explícita, no un efecto del logout normal.
13. Para buscar dentro de colecciones, `EXISTS` evita duplicados; con `open-in-view=false`, inicializar las colecciones en el servicio es obligatorio.
14. Un formulario multipart necesita que el contenedor parsee el cuerpo antes de Spring Security; sin `MultipartFilter`, el CSRF falla con 403 aunque el hidden input esté presente.
15. Validar el content type no alcanza para una foto: hay que leer el contenido real, verificar dimensiones y re-codificar para descartar archivos disfrazados.
16. Archivar y restaurar son cambios de estado: van por POST con CSRF, no por enlaces GET.
17. En MockMvc, el `MultipartFilter` del contenedor no ve las partes mockeadas; el perfil de test lo desactiva y el flujo real se verifica en navegador.
18. MockMvc no reproduce el error dispatch del contenedor; para probar la página de error hay que pedir `/error` con `Accept: text/html` y los atributos de status.
19. `git archive` produce un ZIP limpio solo con archivos versionados; es más confiable que copiar carpetas a mano.
20. Un healthcheck de app sin Actuator puede usar `curl` contra `/login`, pero hay que instalar `curl` en la imagen runtime.
21. Un filtro JWT que setea la autenticación en cada request puede hacer que `SessionManagementFilter` ejecute `CsrfAuthenticationStrategy` en cada request; guardar el contexto en un `SecurityContextRepository` estable evita la rotación.

## Pendiente de completar durante la implementación

- Resultados reales de los tests y del build.
- Capturas o descripción de los flujos verificados.
- Correcciones que aparezcan al implementar.
- Enlaces al commit de cada tanda.
