# 03 — Decisiones técnicas

Este documento registra las decisiones que afectan el diseño, las alternativas que se descartaron y los riesgos que quedan. La idea es que cualquier persona —y el autor en la entrevista— pueda entender **por qué** el sistema es así, no solo **cómo** quedó.

## Índice de decisiones

| ID | Decisión | Estado |
|---|---|---|
| D01 | Monolito Spring Boot + Thymeleaf | Aceptada |
| D02 | `Persona` + `Cliente`/`Proveedor` con herencia `JOINED` | Aceptada |
| D03 | Una persona es cliente o proveedor, no ambos | Aceptada |
| D04 | Campos propios de cada subtipo | Aceptada |
| D05 | JWT en cookie `HttpOnly` | Aceptada |
| D06 | CSRF con cookie y hidden input | Aceptada |
| D07 | Revocación por `token_version` y “Cerrar todas las sesiones” | Aceptada |
| D08 | BCrypt strength 12 | Aceptada |
| D09 | MySQL + `schema.sql` + `ddl-auto=validate` | Aceptada |
| D10 | Sin CORS | Aceptada |
| D11 | Foto re-codificada y servida autenticada | Aceptada |
| D12 | Borrado lógico simple | Aceptada |
| D13 | Usuario semilla, sin registro público | Aceptada |
| D14 | 6 tests de integración | Aceptada |
| D15 | Seed con avatares generados | Aceptada |
| D16 | Demo en VPS como extra | Aceptada |
| D17 | Sin dashboard ni CSV | Aceptada |
| D18 | Documento único por tipo | Aceptada |
| D19 | Diseño de referencia con Stitch, implementación propia | Aceptada |
| D20 | Correo único global | Aceptada |
| D21 | Lectura con Specification y colecciones inicializadas | Aceptada |
| D22 | CSRF en formularios multipart con `MultipartFilter` | Aceptada |
| D23 | Página de error propia y cabeceras de hardening | Aceptada |
| D24 | Docker multi-stage, compose y ZIP con `git archive` | Aceptada |
| D25 | CSRF estable en una app JWT stateless | Aceptada |

## D01 — Monolito Spring Boot + Thymeleaf

**Contexto:** el enunciado pide “un solo proyecto que incluya pantallas y servidor, con una base de datos relacional”.

**Alternativas:**

- SPA Angular + API REST: más piezas, dos despliegues, CORS y guards que no protegen el servidor.
- Monolito con Thymeleaf: un solo artefacto, render en servidor, seguridad en el filtro.

**Decisión:** monolito Spring Boot + Thymeleaf.

**Consecuencias:** menos infraestructura y menos superficie; la autenticación se resuelve en el servidor. El costo es una UI menos interactiva, aceptable para el alcance.

## D02 — `Persona` + `Cliente`/`Proveedor` con herencia `JOINED`

**Contexto:** clientes y proveedores comparten identidad y medios de contacto, pero tienen datos distintos.

**Alternativas:**

- Una sola tabla `persona` con `tipo` y columnas opcionales: simple, pero columnas nulas y datos mezclados.
- `SINGLE_TABLE` con discriminador: simple y rápido, pero el mismo problema de columnas nulas.
- `JOINED`: tabla base + tabla por subtipo, PK compartida.

**Decisión:** `JOINED`.

**Consecuencias:** el esquema queda normalizado y los datos de cada subtipo viven en su tabla. El costo es un JOIN al leer; con el volumen esperado no es relevante. Se documenta `SINGLE_TABLE` como alternativa válida si el volumen creciera.

## D03 — Una persona es cliente o proveedor, no ambos

**Contexto:** en la vida real una persona puede comprar y vender. El ejercicio no exige el doble rol.

**Alternativas:**

- Una persona, un rol: herencia simple.
- Una persona, ambos roles: relación muchos-a-muchos con roles; los datos comerciales van en la relación, no en la subclase.

**Decisión:** un rol por persona.

**Consecuencias:** el modelo y el formulario son simples. Si el negocio necesitara ambos roles, habría que migrar a una relación con roles; se documenta como mejora futura, no se simula con un booleano.

## D04 — Campos propios de cada subtipo

**Contexto:** sin campos propios, `Cliente` y `Proveedor` serían subclases vacías y la herencia no tendría justificación.

**Decisión:**

- `Cliente.preferencias` (500, opcional): qué suele pedir, cómo prefiere el contacto, observaciones.
- `Proveedor.empresa` (120, opcional): empresa o rubro.
- `Proveedor.productos_servicios` (500, opcional): qué provee.

**Consecuencias:** el caso de uso se siente real y la herencia se justifica. Se evita convertirlo en un CRM/ERP: no hay catálogo, stock, precios ni historial de ventas.

## D05 — JWT en cookie `HttpOnly`

**Contexto:** el autor conoce JWT de proyectos Angular, donde un interceptor agrega `Authorization: Bearer <token>`. En Thymeleaf no hay SPA ni interceptor: cada clic es una request completa del navegador.

**Alternativas:**

- JWT en `localStorage` + JavaScript que lo adjunte: obliga a reconstruir una SPA; el token es legible por XSS.
- JWT en cookie `HttpOnly`: el navegador la envía sola; el filtro valida el mismo JWT.
- Sesión de Spring Security: simple, pero el autor quería mantener JWT y poder explicarlo.

**Decisión:** JWT en cookie `HttpOnly`, `Secure` en producción, `SameSite=Lax`, `Path=/`.

**Consecuencias:** el token no es legible por JavaScript; se mitiga el robo por XSS. La cookie viaja automáticamente, así que aparece el riesgo de CSRF (D06). El JWT sigue siendo el mismo: cambia el sobre, no la validación.

## D06 — CSRF con cookie y hidden input

**Contexto:** una cookie de autenticación se envía automáticamente; un sitio malicioso podría disparar un POST con la sesión del usuario.

**Decisión:** CSRF habilitado con `CookieCsrfTokenRepository` (cookie `HttpOnly`) y el hidden input que Thymeleaf agrega al usar `th:action`. `SameSite=Lax` como defensa adicional.

**Consecuencias:** los formularios deben renderizarse con `th:action`; los POST sin token se rechazan. El token CSRF no es el token de autenticación y no se guarda en la sesión.

## D07 — Revocación por `token_version` y “Cerrar todas las sesiones”

**Contexto:** un JWT es stateless: no se puede revocar por sí solo. Si se roba, sigue válido hasta `exp`. En el proyecto anterior Depósito ya se usó `token_version` para invalidar tokens al cambiar claves o desactivar cuentas.

**Alternativas:**

- No revocar: solo `exp`. Simple, pero deja el riesgo.
- Blacklist de `jti`: más estado y limpieza.
- `token_version` por usuario: un entero; los tokens llevan `ver`; al incrementar, los anteriores dejan de validar.

**Decisión:** `usuario.token_version` + claim `ver`; el filtro compara; “Cerrar todas las sesiones” incrementa la versión y borra la cookie actual.

**Consecuencias:** se puede invalidar todo de una vez y el patrón es fácil de explicar. El costo es una consulta a la base por request para leer la versión; para este volumen es aceptable. No hay refresh token en este proyecto; el token de acceso dura 7 días con renovación deslizante.

**Implementado en Slice 4:** claim `ver`, comparación en `JwtAuthenticationFilter`, firma con la versión vigente en el login y `POST /sesiones/cerrar-todas` con botón en el home.

## D08 — BCrypt strength 12

**Contexto:** las contraseñas nunca se guardan en texto plano ni con un hash rápido.

**Alternativas:**

- SHA-256: rápido; un GPU prueba miles de millones por segundo. No sirve para contraseñas.
- BCrypt: lento a propósito, con salt por contraseña y costo configurable.
- Argon2id: recomendado moderno, con costo de memoria; más dependencia y más que explicar.

**Decisión:** BCrypt strength 12.

**Consecuencias:** cada login cuesta del orden de 200–400 ms; el atacante paga ese costo por intento. 12 es el equilibrio para este proyecto; 10 es el default de Spring Security, 14 puede ser un vector de DoS sin rate limiting. BCrypt trunca a 72 bytes: se valida ese máximo. Se documenta Argon2id como mejora.

## D09 — MySQL + `schema.sql` + `ddl-auto=validate`

**Contexto:** el esquema debe ser reproducible y el evaluador debe poder crear la base siguiendo el README.

**Alternativas:**

- `ddl-auto=update`: cómodo, pero implícito y riesgoso.
- Flyway/Liquibase: correcto para evolución, pero agrega una herramienta y un paso más para un esquema que no cambia durante el ejercicio.
- `schema.sql` explícito + `validate`: el esquema se lee y se versiona con el código.

**Decisión:** `schema.sql` + `data.sql` + `ddl-auto=validate`.

**Consecuencias:** si una entidad y el SQL se desincronizan, la aplicación falla al arrancar; es deseable. Las migraciones versionadas quedan como mejora cuando el esquema evolucione.

## D10 — Sin CORS

**Contexto:** el autor propuso implementar CORS como parte de la seguridad. CORS no es una protección: es un mecanismo del navegador para permitir orígenes cruzados.

**Alternativas:**

- Configurar CORS permisivo: abre la API a otros orígenes; no protege.
- Configurar CORS restrictivo para un `/api` que no existe: ruido.
- No configurar CORS: el monolito es mismo origen.

**Decisión:** no se configura CORS. Se documenta el porqué y qué se haría si existiera un frontend separado: allowlist explícita, credenciales y CSRF.

**Consecuencias:** menos configuración y menos falsa sensación de seguridad. La seguridad real está en autenticación, CSRF, cookies, CSP, validación y uploads.

## D11 — Foto re-codificada y servida autenticada

**Contexto:** aceptar archivos subidos es una superficie de ataque: extensión falsa, MIME falso, payloads embebidos, path traversal, XSS por SVG.

**Decisión:**

- JPG/PNG, máximo 2 MB, mínimo 200×200, máximo 4000×4000.
- Validar contenido real con `ImageIO.read`.
- Re-codificar a JPEG con fondo blanco; se pierde el EXIF y se descartan payloads.
- Nombre UUID; nunca el nombre original.
- Guardar fuera de `static/`; servir por controller autenticado con `Content-Type` correcto y `X-Content-Type-Options: nosniff`.
- Al reemplazar, borrar la anterior; al archivar, conservarla.

**Consecuencias:** no se pueden subir SVG/HTML/PDF disfrazados. Se pierde la transparencia de PNG y el EXIF; es aceptable para fotos de contacto.

## D12 — Borrado lógico simple

**Contexto:** el autor quería aprender borrado lógico, pero sin convertir el ejercicio en una papelera compleja.

**Alternativas:**

- Borrado físico: simple; pierde historial.
- Borrado lógico con papelera separada, purga y auditoría: más alcance.
- Borrado lógico simple: `archivado_en`, toggle, restaurar.

**Decisión:** borrado lógico simple.

**Consecuencias:** el documento y el correo siguen únicos y un contacto archivado bloquea la creación de otro con el mismo documento o correo; el error sugiere restaurarlo. No hay purga desde la UI. El costo es un filtro extra en las consultas y un estado más que probar. Implementado en el Slice 7 con `archivado_en`, toggle “Ver archivados” y acciones de archivar/restaurar.

## D13 — Usuario semilla, sin registro público

**Contexto:** el enunciado pide que solo entren usuarios registrados y que el README explique cómo crear un usuario de prueba.

**Alternativas:**

- Registro público con verificación: suma correo, tokens y superficie.
- Registro público sin verificación: cuentas basura y riesgo.
- Usuario semilla: `data.sql` crea una cuenta; el README explica cómo crear otra con BCrypt.

**Decisión:** usuario semilla, sin registro público.

**Consecuencias:** menos superficie y menos código. Para agregar un usuario se ejecuta un INSERT con un hash BCrypt generado localmente; el README lo documenta. No hay roles: todos los usuarios autenticados tienen el mismo nivel.

## D14 — 6 tests de integración

**Contexto:** el enunciado valora las pruebas y el autor tiene que poder explicarlas.

**Decisión:** suite de integración con MockMvc y H2. Los seis casos originales se completaron en el Slice 8:

1. Documento duplicado (mismo tipo y número).
2. Mismo número en tipos distintos (permitido).
3. Teléfono inválido.
4. Contacto sin medio de contacto.
5. Acceso sin sesión.
6. Token viejo tras “Cerrar todas las sesiones”.

Se sumaron tests de correo duplicado, CSRF, cabeceras de seguridad, cookie de sesión, error 404 y uploads (`FotoStorageServiceTest`: tamaño, dimensiones, contenido real y path traversal).

**Consecuencias:** la suite quedó en 37 tests. Cubren las reglas que más se evalúan sin prometer cobertura total; el rate limiting y los flujos de despliegue siguen afuera.

## D15 — Seed con avatares generados

**Contexto:** el ZIP y la demo deben arrancar con datos para probar, pero el enunciado exige foto en cada contacto.

**Decisión:** seed de 6 contactos ficticios (3 clientes, 3 proveedores), con avatares generados al arrancar (iniciales + color) y fotos guardadas en el directorio de uploads. Corre solo si la base está vacía; se apaga con `CONTACTOS_SEED_DEMO_DATA=false`; en tests está apagado.

**Consecuencias:** no se meten binarios en el repositorio, el seed respeta la regla de la foto y la demo se puede probar de entrada. Los datos son ficticios; no hay PII real.

## D16 — Demo en VPS como extra

**Contexto:** el enunciado pide repo + ZIP; el autor quiere que además se pueda probar online.

**Decisión:** desplegar la misma versión en un VPS con Easypanel, MySQL y Dockerfile; dominio `contactos.terandigital.com`; HTTPS; `noindex`; datos ficticios; usuario demo.

**Consecuencias:** el evaluador puede probar sin instalar. El costo es operativo: variables, volumen de uploads, backups y reset de datos si la demo se ensucia. El ZIP sigue siendo la entrega principal.

## D17 — Sin dashboard ni CSV

**Contexto:** el enunciado premia “algo más pequeño, bien pensado” y advierte que no evalúa cantidad de funciones.

**Decisión:** no se agregan dashboard, gráficos, exportación CSV ni importación Excel. Se listan como mejoras futuras.

**Consecuencias:** el esfuerzo se concentra en reglas, seguridad, tests y documentación. Si sobrara tiempo, la importación CSV sería la primera mejora por su relación con el problema original de las hojas de cálculo.

## D18 — Documento único por tipo

**Contexto:** el modelo inicial exigía DNI. El autor pidió admitir otro documento además del DNI para clientes extranjeros o con documentación distinta.

**Alternativas:**

- DNI obligatorio: simple, pero deja afuera a extranjeros.
- DNI + documento adicional: dos campos y dos unicidades; rígido.
- Varios documentos por contacto: tabla hija; más flexible, más UI y pruebas.
- Un documento con tipo: `tipo_documento` + `numero_documento`, único por tipo.

**Decisión:** un documento por contacto, con tipo: `DNI`, `CE`, `PASAPORTE`, `DOCUMENTO_UNICO`. Unicidad por `(tipo_documento, numero_documento)`.

**Consecuencias:** el cliente peruano usa DNI y el extranjero CE/pasaporte/documento único. El mismo número puede existir en tipos distintos. La validación del DNI es exacta; CE/pasaporte/documento único usan longitud y alfabeto amplios. El seed incluye un contacto con CE para demostrar el caso. No se valida el dígito verificador del DNI ni el formato específico de cada país.

## D19 — Diseño de referencia con Stitch, implementación propia

**Contexto:** el autor pidió sumar Stitch como herramienta de diseño y documentarla.

**Alternativas:**

- Diseñar directo en CSS: más rápido, pero sin exploración visual.
- Copiar el HTML generado por Stitch: trae Tailwind/CDN, fuentes externas y markup difícil de defender.
- Usar Stitch como referencia y reconstruir en Thymeleaf: más trabajo, pero el código es propio y explicable.

**Decisión:** generar 5 pantallas en Stitch (login, lista, detalle, formulario y archivados) con dirección editorial cálida; guardar screenshots en `docs/design/`; documentar prompts, decisiones y cambios en `docs/06-diseno-ui.md`; implementar en Thymeleaf + Bootstrap + CSS propio; fuentes Newsreader y Public Sans servidas localmente.

**Consecuencias:** hay una referencia visual consistente y una narrativa real de uso de IA. El diseño no se copia: se adapta a la CSP, a la accesibilidad y a los componentes de Thymeleaf. El proyecto previo “Gestor de Contactos Empresarial” (azul/material) se revisó y se descartó porque no coincidía con el brief aprobado.

## D20 — Correo único global

**Contexto:** el modelo inicial usaba unique `(persona_id, direccion)`, lo que permitía que dos contactos compartieran una casilla. El autor cuestionó que un correo pudiera pertenecer a dos personas.

**Alternativas:**

- Único por contacto: permite casillas compartidas (`ventas@...`), pero deja ambigüedad al buscar y asignar.
- Único global: un correo = un contacto; más simple de entender y de defender.
- Tabla de casillas compartidas: más compleja y fuera del alcance.

**Decisión:** unique global sobre `direccion`; un correo pertenece a un solo contacto, incluso si está archivado.

**Consecuencias:** se elimina la ambigüedad y se refuerza la calidad del dato. Si el negocio necesita una casilla compartida, se modela como dato de la empresa o como lista de distribución, no como dos contactos con el mismo correo. La comparación es case-insensitive por normalización a minúsculas y collation `utf8mb4_unicode_ci`. La base rechaza duplicados; el servicio dará un mensaje amigable en Slice 6.

## D21 — Lectura con Specification y colecciones inicializadas

**Contexto:** la lista y el detalle necesitan teléfonos y correos; `open-in-view` está desactivado. La búsqueda debe cubrir campos de tablas hijas sin duplicar contactos.

**Alternativas:**

- `open-in-view=true`: simple, pero mantiene la sesión abierta durante la vista.
- DTOs de lectura: eficiente, pero más mapeo para este alcance.
- `@EntityGraph`: útil para el detalle, menos directo para búsquedas dinámicas.
- `Specification` con `EXISTS` + inicializar colecciones en el servicio.

**Decisión:** `Specification` con subconsultas `EXISTS` para teléfono/correo; `Hibernate.initialize` de las colecciones dentro de la transacción de solo lectura.

**Consecuencias:** no hay filas duplicadas por joins ni `LazyInitializationException` en Thymeleaf. Se agregan algunas consultas por página; con más volumen convendría un DTO de lectura o `@EntityGraph`.

## D22 — CSRF en formularios multipart con `MultipartFilter`

**Contexto:** el formulario de alta/edición envía `multipart/form-data` por la foto. Spring Security valida el CSRF en su cadena de filtros, antes de que Spring MVC parsee el cuerpo multipart. Sin ayuda, el token `_csrf` del formulario no está disponible y el POST devuelve 403.

**Alternativas:**

- Deshabilitar CSRF solo en las rutas de contacto: abre una brecha y rompe la regla del proyecto.
- Enviar el token por query string: queda en logs e historial; no es aceptable.
- Registrar `MultipartFilter` antes de la cadena de seguridad: el contenedor parsea el multipart y el parámetro `_csrf` llega al filtro.

**Decisión:** `MultipartConfig` registra `MultipartFilter` con orden `SecurityProperties.DEFAULT_FILTER_ORDER - 1` y el bean `multipartResolver`.

**Consecuencias:** el formulario conserva CSRF normal y la subida funciona. El costo es un parseo temprano del multipart; el límite de tamaño de Spring sigue aplicando. Los tests de MockMvc no ejercitan esta cadena; se verificó en navegador con el POST real. En el perfil `test` el filtro se desactiva porque MockMvc ya simula el multipart y el `StandardServletMultipartResolver` del contenedor no ve las partes mockeadas.

## D23 — Página de error propia y cabeceras de hardening

**Contexto:** la app se expone como demo y el enunciado pide errores sin stack trace. La página blanca de Spring Boot no da contexto y el contenido no debe indexarse.

**Decisión:**

- `templates/error.html` con mensajes para 404, 403 y el resto de los errores; sin excepción, mensaje interno ni stack trace.
- `server.error.include-message=never`, `include-stacktrace=never`, `include-exception=false` e `include-binding-errors=never`.
- `X-Robots-Tag: noindex, nofollow` y meta `robots` en todas las pantallas.
- `Permissions-Policy` para cámara, micrófono y geolocalización.
- Se mantienen CSP, `X-Frame-Options: DENY`, `Referrer-Policy` y `X-Content-Type-Options`.

**Consecuencias:** los errores no filtran detalles y la demo no se indexa. No se agrega rate limiting ni se cambia la arquitectura; eso sigue en mejoras futuras.

## D24 — Docker multi-stage, compose y ZIP con `git archive`

**Contexto:** la entrega necesita un ZIP reproducible y, como extra, una demo fácil de levantar en un VPS.

**Alternativas:**

- Jar manual + instrucciones: simple, pero depende de Java y MySQL instalados.
- Imagen única con Maven y JRE: más pesada y con herramientas de build en runtime.
- Multi-stage con JRE y usuario no root + compose con MySQL y volúmenes.

**Decisión:** Dockerfile multi-stage, compose con `db` y `app`, healthchecks, volúmenes `mysql_data`/`uploads_data`, y ZIP generado con `git archive` desde el commit final.

**Consecuencias:** `docker compose up -d --build` levanta todo en local; el ZIP solo contiene archivos versionados y excluye secretos, uploads y `target`. El VPS queda documentado en `docs/05` pero no se despliega sin DNS ni credenciales. El healthcheck usa `curl` contra `/login`; no se agrega Actuator para no sumar dependencia ni endpoints.

## D25 — CSRF estable en una app JWT stateless

**Contexto:** el `JwtAuthenticationFilter` setea la autenticación en cada request. `SessionManagementFilter` la interpretaba como un login nuevo y ejecutaba `CsrfAuthenticationStrategy`, que borraba y regeneraba el token CSRF en cada request. El navegador podía enviar el hidden token de una página con la cookie de otra y recibía 403 al guardar una foto o cerrar sesión.

**Alternativas:**

- Desactivar la rotación con `NullAuthenticatedSessionStrategy`: una línea, pero el token tampoco se renueva en el login.
- Guardar el `SecurityContext` en un `RequestAttributeSecurityContextRepository` y configurarlo en `SecurityConfig`: el filtro JWT deja de parecer un login nuevo en cada request.
- Mover el CSRF a sesión: contradice la decisión stateless.

**Decisión:** `RequestAttributeSecurityContextRepository` compartido entre `SecurityConfig` y `JwtAuthenticationFilter`; el filtro guarda el contexto después de autenticar. La rotación de CSRF deja de ocurrir en cada request.

**Consecuencias:** el token CSRF queda estable y el formulario funciona en el navegador. Se agrega el test `deberiaMantenerElTokenCsrfEntreRequests`; la suite pasa a 37 tests. La rotación en el login tampoco ocurre, aceptable para una app stateless donde el token sigue siendo aleatorio, `HttpOnly` y validado en cada POST.

## Decisiones del programador y propuestas del agente

| Tema | Quién lo propuso | Qué pasó |
|---|---|---|
| `Persona` + `Cliente`/`Proveedor` | Luis | Se aceptó; el agente recomendó `JOINED` y una persona un solo rol. |
| JWT | Luis | Se aceptó; el agente corrigió el transporte a cookie `HttpOnly` porque Thymeleaf no tiene interceptor. |
| CORS | Luis | El agente explicó que no aplica en mismo origen; se descartó y quedó documentado. |
| BCrypt | Luis | Se aceptó; el agente fijó strength 12 y el límite de 72 bytes. |
| MySQL | Luis | Se aceptó; el agente agregó `schema.sql` + `validate` en lugar de `ddl-auto=update`. |
| Thymeleaf | Luis | Se aceptó; el agente explicó cómo se protegen las vistas sin guards. |
| Campos de subtipo | Luis | Se aceptaron los tres campos mínimos; el agente frenó el catálogo/ERP. |
| Documento único por tipo | Luis | El agente propuso un documento con tipo (DNI/CE/pasaporte/documento único) y unicidad por tipo; Luis lo aprobó. |
| Correo único global | Luis | El autor cuestionó la casilla compartida; se cambió a unique global sobre `direccion`. |
| Lectura de contactos | Agente | `Specification` + `EXISTS` + `Hibernate.initialize`; implementado y revisado en Slice 5. |
| Borrado lógico | Luis | El agente explicó el costo en la unicidad del documento y propuso la versión simple; Luis la aprobó. |
| Tests de integración | Luis | Se aceptaron 6 tests explicables. |
| Diseño con Stitch | Luis | El agente propuso usarlo como referencia, no copiar el HTML, y documentarlo; Luis lo aprobó. |
| Sin dashboard/CSV | Luis | Se aceptó cerrar el alcance; quedan como mejoras. |
| Revocación de tokens | Luis | El agente mostró el precedente de Depósito y propuso `token_version` + botón; Luis lo aprobó. |
| Seed de datos | Luis | Se aceptó; el agente corrigió “sin foto” por avatares generados para no romper la regla. |
| Demo en VPS | Luis | Se aceptó como extra; el agente propuso Easypanel + Dockerfile + MySQL. |

## Descartes explícitos

| Se descartó | Por qué |
|---|---|
| JWT en `localStorage` | En Thymeleaf el servidor no lo recibe; además es legible por XSS. |
| CORS permisivo | No protege; abre la API a otros orígenes. |
| `ddl-auto=update` | Esquema implícito y difícil de reproducir. |
| Registro público | No lo pide el enunciado; suma verificación, correo y superficie. |
| Dashboard/CSV | Diluyen el alcance; el enunciado premia lo pequeño y bien pensado. |
| Borrado físico | El autor quería aprender borrado lógico; se eligió la versión simple. |
| Papelera separada/purga | Más UI y estados; no aporta al núcleo evaluado. |
| SHA-256 para contraseñas | Hash rápido; inseguro para credenciales. |
| `SINGLE_TABLE` | Columnas nulas; `JOINED` se explica mejor con los subtipos. |
| API REST para SPA | El enunciado pide monolito; no se necesita. |
| DNI obligatorio | Dejaba afuera a extranjeros; se pasó a documento con tipo. |
| Copiar el HTML de Stitch | Trae Tailwind/CDN, fuentes externas y markup difícil de defender; se reconstruye en Thymeleaf. |
| Correo compartido entre dos contactos | Se decidió que un correo pertenece a un solo contacto; una casilla compartida se modela aparte. |

## Riesgos conocidos y mitigaciones

| Riesgo | Impacto | Mitigación actual | Mejora futura |
|---|---|---|---|
| Token robado válido hasta 7 días | Alto | Cookie `HttpOnly`, HTTPS, “Cerrar todas las sesiones” | Refresh rotation, tokens más cortos, detección de reuso |
| Revocación consulta la BD en cada request | Medio | Aceptable para el volumen | Cache de versión o blacklist distribuida |
| Sin rate limiting en login | Alto | BCrypt 12 y errores genéricos | Bucket4j / bloqueo temporal |
| Un solo tenant | Medio | Aceptado por el alcance | `empresa_id` y aislamiento |
| Uploads en disco local | Medio | Validación, re-código, volumen | S3/MinIO + backups |
| Demo pública con CRUD | Medio | Datos ficticios, `noindex` | Reset programado o usuario de solo lectura |
| Sin auditoría de cambios | Medio | Timestamps básicos | Tabla de auditoría |
| Sin validación específica de CE/pasaporte ni checksum de DNI | Bajo | Longitud/alfabeto + unicidad | Validación por país y checksum |
| Sin purga de archivados | Bajo | Se conserva historial | Purga administrativa |
| Sin backups automáticos | Alto en producción | Documentado | Dump programado + prueba de restore |

## Mejoras futuras

1. Rate limiting y bloqueo por intentos fallidos.
2. Refresh token con rotación e invalidación.
3. Importación CSV/Excel con vista previa y reporte de errores.
4. Almacenamiento de fotos en objeto.
5. Migraciones versionadas.
6. Roles y multi-empresa.
7. Auditoría de cambios.
8. Dashboard y exportación CSV.
9. Validación específica de CE/pasaporte y del dígito verificador del DNI.
10. Purga administrativa de archivados.
