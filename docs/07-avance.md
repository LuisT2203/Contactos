# 07 — Avance de implementación

## Estado general

| Slice | Contenido | Estado | Commit |
|---|---|---|---|
| 0 | Documento único por tipo, reglas, decisiones y plan | Completado | `358b652` |
| 0.5 | Referencia visual con Stitch, 5 screenshots y `docs/06` | Completado | `ae7773d` |
| 1 | Esqueleto Spring Boot, MySQL, portada y test de contexto | Completado | `chore: bootstrap Spring Boot monolith` |
| 2 | Dominio, esquema completo y seed | Pendiente | — |
| 3 | Login/logout con JWT en cookie y CSRF | Pendiente | — |
| 4 | Revocación con versión de token | Pendiente | — |
| 5 | Lista, búsqueda, filtros, paginación y detalle | Pendiente | — |
| 6 | Alta/edición, validadores y foto | Pendiente | — |
| 7 | Archivar/restaurar | Pendiente | — |
| 8 | Tests de integración y hardening | Pendiente | — |
| 9 | Docker, despliegue y ZIP | Pendiente | — |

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

## Próximo paso

Slice 2: entidades `Usuario`, `Persona`, `Cliente`, `Proveedor`, `Telefono`, `Correo` y `TipoDocumento`; repositorios; esquema completo; `data.sql` con usuario demo; seed de 6 contactos ficticios con avatares generados.
