# 02 — Modelo de datos y reglas

## Diagrama entidad-relación

```mermaid
erDiagram
    USUARIO {
        bigint id PK
        varchar nombre
        varchar email UK
        varchar password_hash
        int token_version
        datetime creado_en
    }

    PERSONA {
        bigint id PK
        varchar tipo
        varchar tipo_documento
        varchar numero_documento
        varchar nombres
        varchar apellidos
        varchar foto_path
        datetime creado_en
        datetime actualizado_en
        datetime archivado_en
    }

    CLIENTE {
        bigint persona_id PK, FK
        varchar preferencias
    }

    PROVEEDOR {
        bigint persona_id PK, FK
        varchar empresa
        varchar productos_servicios
    }

    TELEFONO {
        bigint id PK
        bigint persona_id FK
        varchar numero
        varchar tipo
        datetime creado_en
    }

    CORREO {
        bigint id PK
        bigint persona_id FK
        varchar direccion
        datetime creado_en
    }

    PERSONA ||--o| CLIENTE : "es"
    PERSONA ||--o| PROVEEDOR : "es"
    PERSONA ||--o{ TELEFONO : "tiene"
    PERSONA ||--o{ CORREO : "tiene"
```

`USUARIO` es independiente de `PERSONA`: una cuenta de acceso no es un contacto de la agenda. Esto evita mezclar datos de autenticación con datos comerciales.

## Herencia

- `Persona` es la entidad base.
- `Cliente` y `Proveedor` heredan con `@Inheritance(strategy = JOINED)`.
- La tabla `persona` tiene la columna discriminadora `tipo` (`CLIENTE`/`PROVEEDOR`).
- Las tablas `cliente` y `proveedor` comparten la PK con `persona` mediante FK.
- Una persona es cliente **o** proveedor. No se modela el doble rol; si se necesitara, habría que pasar a una relación muchos-a-muchos con roles y mover los datos comerciales a la relación.

**Por qué `JOINED` y no `SINGLE_TABLE`:** evita columnas nulas y deja cada dato en su tabla. El costo es un JOIN al leer; con el volumen esperado es irrelevante. La comparación está en `docs/03`.

## Tablas

### `usuario`

| Columna | Tipo | Restricciones |
|---|---|---|
| `id` | BIGINT | PK, autoincremental |
| `nombre` | VARCHAR(100) | NOT NULL |
| `email` | VARCHAR(150) | NOT NULL, UNIQUE, minúsculas |
| `password_hash` | VARCHAR(100) | NOT NULL; BCrypt |
| `token_version` | INT | NOT NULL, default 0 |
| `creado_en` | DATETIME | NOT NULL |

### `persona`

| Columna | Tipo | Restricciones |
|---|---|---|
| `id` | BIGINT | PK, autoincremental |
| `tipo` | VARCHAR(20) | NOT NULL; discriminador `CLIENTE`/`PROVEEDOR` |
| `tipo_documento` | VARCHAR(20) | NOT NULL; `DNI`, `CE`, `PASAPORTE`, `DOCUMENTO_UNICO` |
| `numero_documento` | VARCHAR(20) | NOT NULL |
| `nombres` | VARCHAR(100) | NOT NULL |
| `apellidos` | VARCHAR(100) | NOT NULL |
| `foto_path` | VARCHAR(255) | NOT NULL |
| `creado_en` | DATETIME | NOT NULL |
| `actualizado_en` | DATETIME | NOT NULL |
| `archivado_en` | DATETIME | NULL; distinto de null = archivado |

Índice único `(tipo_documento, numero_documento)`.

### `cliente`

| Columna | Tipo | Restricciones |
|---|---|---|
| `persona_id` | BIGINT | PK, FK a `persona.id`, ON DELETE CASCADE |
| `preferencias` | VARCHAR(500) | NULL |

### `proveedor`

| Columna | Tipo | Restricciones |
|---|---|---|
| `persona_id` | BIGINT | PK, FK a `persona.id`, ON DELETE CASCADE |
| `empresa` | VARCHAR(120) | NULL |
| `productos_servicios` | VARCHAR(500) | NULL |

### `telefono`

| Columna | Tipo | Restricciones |
|---|---|---|
| `id` | BIGINT | PK, autoincremental |
| `persona_id` | BIGINT | NOT NULL, FK a `persona.id`, ON DELETE CASCADE |
| `numero` | VARCHAR(9) | NOT NULL; solo dígitos normalizados |
| `tipo` | VARCHAR(10) | NOT NULL; `CELULAR`/`FIJO` |
| `creado_en` | DATETIME | NOT NULL |

Índice único `(persona_id, numero)`.

### `correo`

| Columna | Tipo | Restricciones |
|---|---|---|
| `id` | BIGINT | PK, autoincremental |
| `persona_id` | BIGINT | NOT NULL, FK a `persona.id`, ON DELETE CASCADE |
| `direccion` | VARCHAR(254) | NOT NULL; minúsculas |
| `creado_en` | DATETIME | NOT NULL |

Índice único `direccion`: un correo pertenece a un solo contacto.

## Reglas de negocio

### R01 — Documento único

- Cada contacto tiene **un** documento, compuesto por tipo + número.
- Tipos y formatos:

| Tipo | Formato | Ejemplo |
|---|---|---|
| DNI | 8 dígitos | `01234567` |
| CE | 9–12 alfanumérico | `001234567` |
| Pasaporte | 6–12 alfanumérico | `AB123456` |
| Documento único | 4–20 alfanumérico | `DU123456` |

- Normalización:
  - Recortar espacios.
  - DNI: quitar espacios, puntos y guiones; debe quedar solo en dígitos.
  - CE, pasaporte y documento único: quitar espacios y guiones; convertir a mayúsculas.
- Se guarda como `VARCHAR(20)` para no perder ceros a la izquierda.
- La unicidad es por `(tipo_documento, numero_documento)`, **incluidos los archivados**.
- El mismo número puede existir en tipos distintos: un DNI `12345678` y un pasaporte `12345678` son documentos diferentes.
- No se valida el dígito verificador del DNI ni un formato específico por país para CE/pasaporte; se valida tipo, longitud y alfabeto. Queda como mejora futura.
- Si el documento pertenece a un contacto archivado, el error sugiere restaurarlo en lugar de crear otro.

### R02 — Nombres y apellidos

- Obligatorios, entre 1 y 100 caracteres.
- Se recortan y se colapsan espacios repetidos.
- Se permiten letras Unicode, espacios, apóstrofes, guiones y puntos. No se impone un alfabeto restrictivo para no rechazar nombres reales.
- No se permiten dígitos.

### R03 — Teléfonos

Se normalizan antes de validar:

1. Quitar espacios, guiones, paréntesis y puntos.
2. Quitar el prefijo `+51` o `0051`.
3. Si quedan 7 dígitos, se asume Lima/Callao y se antepone `01`.
4. Si quedan 8 dígitos y empiezan con `1`, se antepone `0` (Lima con área, sin el cero).
5. Si quedan 8 dígitos y empiezan con `4`–`8`, se antepone `0` (provincia con área, sin el cero).
6. Si quedan 6 dígitos, se rechaza: falta el código de área.
7. Se guardan solo los dígitos normalizados.

Formatos válidos:

| Tipo | Formato | Ejemplo |
|---|---|---|
| Celular | 9 dígitos, empieza con 9 | `926482710` |
| Fijo Lima/Callao | `01` + 7 dígitos; abonado 2–8 | `014567890` |
| Fijo provincias | `0` + área + 6 dígitos; abonado 2–8 | `054234567` |

Códigos de área válidos: `41`–`44`, `51`–`54`, `56`, `61`–`67`, `72`–`74`, `76`, `82`–`84`.

Regex de referencia:

- Celular: `^9\d{8}$`
- Fijo Lima: `^01[2-8]\d{6}$`
- Fijo provincia: `^0(4[1-4]|5[1-46]|6[1-7]|7[2-46]|8[2-4])[2-8]\d{5}$`

La implementación usa un `Set` de códigos de área y valida longitudes; el regex queda como documentación.

### R04 — Correos

- Formato de email válido (`@Email`), máximo 254 caracteres.
- Se normalizan a minúsculas y se recorta el espacio.
- **Único global**: un correo pertenece a un solo contacto. No se puede asignar el mismo correo a dos contactos, ni siquiera a uno archivado.
- La comparación es case-insensitive por normalización a minúsculas y collation `utf8mb4_unicode_ci`.
- Si el correo pertenece a un contacto archivado, el error sugiere restaurarlo.
- No se valida que el dominio exista ni se envía correo de verificación.

### R05 — Al menos un medio de contacto

- Un contacto debe tener al menos un teléfono **o** un correo.
- La regla se valida en el DTO con un validador de clase y se vuelve a comprobar en el servicio.
- Es una interpretación deliberada del enunciado, que menciona “uno o más teléfonos, uno o más correos”. La tensión y el porqué están en `docs/03`.
- La base de datos no puede expresar esta regla con un constraint simple; por eso la defensa principal es el servicio.

### R06 — Foto

- Obligatoria al crear. Al editar, si no se sube una nueva, se conserva la actual.
- Formatos: JPG y PNG. No se acepta WebP porque ImageIO no lo lee sin una dependencia extra.
- Tamaño máximo: 2 MB. Tamaño mínimo: 200×200. Máximo de dimensiones: 4000×4000.
- Se valida el contenido real con `ImageIO.read`, no solo la extensión ni el `Content-Type`.
- Se re-codifica a JPEG con fondo blanco: elimina EXIF y descarta payloads embebidos.
- El nombre es un UUID + `.jpg`; nunca se usa el nombre original.
- Se guarda fuera de `src/main/resources/static` y se sirve por un controller autenticado.
- Al reemplazar la foto se borra la anterior. Al archivar se conserva. No hay borrado definitivo desde la UI.

### R07 — Borrado lógico

- `archivado_en` distinto de null significa archivado.
- La lista normal muestra solo `archivado_en IS NULL`; el toggle “Ver archivados” muestra los archivados.
- Archivar no borra teléfonos, correos, foto ni subtipo.
- Restaurar pone `archivado_en = null`.
- Un contacto archivado no se edita; primero se restaura.
- El documento sigue ocupado por el contacto archivado.
- No hay purga ni borrado definitivo desde la UI.

### R08 — Búsqueda y listado

- Búsqueda insensible a mayúsculas y tildes por: nombres, apellidos, número de documento, teléfono y correo.
- El tipo de documento se muestra en la tabla y en el detalle; la búsqueda usa el número.
- Filtro opcional por tipo de contacto (`CLIENTE`/`PROVEEDOR`).
- Paginación de 10 por página.
- Orden por apellidos y nombres.
- La búsqueda usa `LIKE` con parámetros; nunca concatena SQL.

### R09 — Timestamps

- `creado_en` y `actualizado_en` se completan automáticamente.
- `actualizado_en` cambia en cada edición, archivado o restauración.

## Capas de validación

| Capa | Qué valida | Qué no valida |
|---|---|---|
| DTO | Formato, longitud, obligatoriedad, email, teléfono, documento por tipo, al menos un medio | Unicidad en base, contenido real de la foto |
| Servicio | Documento único (incluido archivado), duplicados dentro del contacto, al menos un medio, foto real, contacto archivado | Formato de campos simples (delegado al DTO) |
| Base de datos | UNIQUE `(tipo_documento, numero_documento)`, UNIQUE de teléfono por persona, UNIQUE global de correo, FKs, NOT NULL | Reglas de formato y de al menos un medio |
| Pantalla | `required`, `maxlength`, `accept`, mensajes inmediatos | Nada: es UX, no seguridad |

## Mensajes de error

- “El DNI debe tener exactamente 8 dígitos.”
- “El CE debe tener entre 9 y 12 caracteres alfanuméricos.”
- “El pasaporte debe tener entre 6 y 12 caracteres alfanuméricos.”
- “El documento único debe tener entre 4 y 20 caracteres alfanuméricos.”
- “Ya existe un contacto con ese documento.”
- “Ese documento pertenece a un contacto archivado. Restauralo o usá otro.”
- “El celular debe tener 9 dígitos y empezar con 9.”
- “El fijo de Lima debe tener el código 01 y 7 dígitos.”
- “El fijo de provincia necesita el código de área (por ejemplo, 054).”
- “Agregá al menos un teléfono o un correo.”
- “Ese correo ya está asignado a otro contacto.”
- “Ese correo pertenece a un contacto archivado. Restauralo o usá otro.”
- “La foto debe ser JPG o PNG de hasta 2 MB y al menos 200×200.”
- “El contacto está archivado. Restauralo para editarlo.”

## Casos borde

| Caso | Comportamiento |
|---|---|
| DNI `01234567` | Válido; se guarda con el cero inicial. |
| Mismo número en DNI y pasaporte | Permitido; son tipos distintos. |
| Mismo número y mismo tipo | Rechazado por el índice único. |
| Dos contactos con el mismo teléfono | Permitido; el teléfono no es único global. |
| Dos contactos con el mismo correo | Rechazado; un correo pertenece a un solo contacto. |
| Mismo correo repetido en un contacto | Rechazado por el índice único global. |
| Correo de un contacto archivado | Sigue ocupado; el error sugiere restaurar. |
| Mismo teléfono repetido en un contacto | Rechazado por el índice único y el servicio. |
| Fijo de 7 dígitos | Se asume Lima y se normaliza a `01` + número. |
| Fijo de 6 dígitos | Rechazado; falta el código de área. |
| `+51 987 654 321` | Se normaliza a `987654321`. |
| `(01) 456-7890` | Se normaliza a `014567890`. |
| Foto con extensión `.jpg` pero contenido PDF | Rechazada por `ImageIO`. |
| Foto de 5000×5000 | Rechazada por dimensiones. |
| Contacto archivado con documento repetido | Rechazado; se sugiere restaurar. |
| Editar un contacto archivado | Rechazado; primero se restaura. |

## Matriz de tests de integración

| Test | Regla |
|---|---|
| `deberiaRechazarDocumentoDuplicadoDesdeFormulario` | R01 |
| `deberiaPermitirMismoNumeroEnTiposDistintos` | R01 |
| `deberiaRechazarTelefonoInvalidoDesdeFormulario` | R03 |
| `deberiaRechazarContactoSinMedioDeContactoDesdeFormulario` | R05 |
| `deberiaRechazarCorreoDuplicadoDesdeFormulario` | R04 |
| `deberiaRedirigirAlLoginSinSesion` | Seguridad de rutas |
| `deberiaRechazarTokenViejoTrasCerrarTodasLasSesiones` | Revocación |
| `deberiaRechazarPostSinCsrf` | CSRF |
| `deberiaEnviarCabecerasDeSeguridad` | Hardening |
| `deberiaCrearCookieDeSesionSegura` | Cookie de sesión |
| `deberiaMostrarError404SinDetalles` | Errores |

Además, `PersonaRepositoryTest` cubre persistencia, documento duplicado y correo duplicado global. `FotoStorageServiceTest` cubre validación de imagen, tamaño, dimensiones y path traversal.
