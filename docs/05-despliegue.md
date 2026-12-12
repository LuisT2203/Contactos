# 05 — Despliegue y demo

## Objetivo

El ejercicio pide un repositorio y un ZIP. Como extra, la misma versión se publica en un VPS para que el evaluador pueda probarla sin instalar nada.

- Demo: `https://contactos.terandigital.com` (pendiente: al cerrar el Slice 9 no había DNS ni acceso al VPS desde el entorno de desarrollo).
- Datos: ficticios. No se cargan datos reales de clientes.
- Acceso: usuario demo indicado en el README.

## Docker completo (recomendado)

```bash
docker compose up -d --build
```

- App: `http://localhost:8080`.
- MySQL: `localhost:3308`.
- El compose espera a que MySQL esté healthy antes de arrancar la app.
- `CONTACTOS_JWT_SECRET` es obligatorio en `.env`; sin esa variable el compose no arranca.
- Volúmenes: `mysql_data` y `uploads_data`.

Para bajar todo:

```bash
docker compose down
```

Los volúmenes se conservan. Para borrarlos también (pierde datos y fotos):

```bash
docker compose down -v
```

## Local con Maven

### Base de datos

```bash
docker compose up -d db
```

El compose publica MySQL en `localhost:3308` para no chocar con los MySQL locales que ya usan 3306 y 3307. El `CONTACTOS_DB_URL` de `.env` debe apuntar a ese puerto; si usás un MySQL propio, cambialo.

O MySQL manual:

```sql
CREATE DATABASE contactos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'contactos'@'localhost' IDENTIFIED BY 'contactos_dev';
GRANT ALL PRIVILEGES ON contactos.* TO 'contactos'@'localhost';
FLUSH PRIVILEGES;
```

### Variables

Copiar `.env.example` a `.env` y completar. La aplicación carga `.env` en desarrollo; en producción se usan variables del panel. `CONTACTOS_JWT_SECRET` no puede quedar con el placeholder.

### Ejecutar

```bash
mvn spring-boot:run
```

## Imagen Docker

El `Dockerfile` incluido es multi-stage:

- Build con `maven:3.9-eclipse-temurin-21`; descarga dependencias y empaqueta sin tests.
- Runtime con `eclipse-temurin:21-jre-jammy`.
- Instala `curl` solo para el healthcheck.
- Corre con usuario no root (`appuser`, UID 1001).
- `/app/uploads` queda preparado para el volumen persistente.
- La JVM se limita con `JAVA_OPTS="-Xms128m -Xmx384m"`.
- Healthcheck: `GET /login` cada 30 segundos.

## Docker Compose local

Servicios:

- `db`: MySQL 8.4, volumen `mysql_data`, base `contactos`, usuario `contactos`, puerto `3308`.
- `app`: build del Dockerfile, puerto `8080`, variables desde `.env`, volumen `uploads_data`, healthcheck propio.

`docker compose up -d --build` levanta todo y el evaluador puede entrar a `http://localhost:8080`. `SPRING_PROFILES_ACTIVE` usa `prod` por defecto en el compose; para HTTP local, `CONTACTOS_COOKIE_SECURE=false` pisa el `true` del perfil.

## Easypanel (VPS)

**Estado:** no ejecutado. Al cerrar el Slice 9 no había DNS para `contactos.terandigital.com`, acceso SSH ni credenciales de Easypanel en el entorno. Los pasos siguientes quedan listos para ejecutar cuando exista acceso; no se inventó un deploy.

### 1. MySQL

- Crear un servicio MySQL 8.
- Nombre interno: `contactos-db` (o el que asigne Easypanel).
- Base: `contactos`.
- Usuario y contraseña fuertes; guardar en el gestor de secretos.
- Volumen persistente para `/var/lib/mysql`.
- No exponer el puerto de MySQL a Internet.

### 2. Aplicación

- Crear un servicio de tipo App desde el repositorio de GitHub.
- Build: Dockerfile del repo.
- Puerto: `8080`.
- Variables de entorno (tabla siguiente).
- Volumen: `/app/uploads`.
- Dominio: `contactos.terandigital.com`.
- HTTPS: Let's Encrypt desde el panel/proxy.
- Auto-deploy al hacer push a `main`.

### Variables de entorno

| Variable | Ejemplo | Notas |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` | Perfil de producción |
| `CONTACTOS_DB_URL` | `jdbc:mysql://contactos-db:3306/contactos?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Lima&characterEncoding=UTF-8` | Host interno del servicio MySQL |
| `CONTACTOS_DB_USER` | `contactos` | No usar root |
| `CONTACTOS_DB_PASSWORD` | `<secreto>` | Gestor de secretos |
| `CONTACTOS_JWT_SECRET` | `<base64 32 bytes>` | Generar y guardar; no reutilizar el de desarrollo |
| `CONTACTOS_UPLOAD_DIR` | `/app/uploads` | Volumen persistente |
| `CONTACTOS_COOKIE_SECURE` | `true` | HTTPS |
| `CONTACTOS_SEED_DEMO_DATA` | `true` | Solo demo; en producción real, `false` |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `framework` | TLS termina en el proxy; sin esto Spring cree que es HTTP |

### Proxy y cookies

Easypanel/Traefik termina TLS. La aplicación debe confiar en los headers del proxy (`server.forward-headers-strategy=framework`) para que:

- `request.isSecure()` sea true.
- Las cookies `Secure` se generen.
- Los redirects usen `https`.

Sin esto, el login puede fallar o las cookies no se envían.

### Demo

- `CONTACTOS_SEED_DEMO_DATA=true` para que haya 6 contactos ficticios si la base está vacía; incluye clientes con DNI y un proveedor con CE para mostrar el documento único por tipo.
- `noindex` ya está implementado en el layout y en la cabecera `X-Robots-Tag: noindex, nofollow`.
- Credenciales demo en el README; cambiarlas si se quiere limitar el acceso.
- Si la demo se llena de basura, se puede reiniciar la base y volver a sembrar.

### Backups

- Dump de MySQL programado (`mysqldump` o el backup del panel).
- Snapshot o backup del volumen de uploads.
- Probar un restore antes de confiar en el backup.

## ZIP de entrega

Se genera desde el commit final con `git archive`, así que solo incluye archivos versionados:

```bash
git archive --format=zip -o ..\gestor-contactos.zip HEAD
```

Incluye:

- Código fuente (`src/`, `pom.xml`, `mvnw`, `.mvn/`).
- `README.md`, `AGENTS.md`, `docs/` y los screenshots.
- `Dockerfile`, `.dockerignore`, `docker-compose.yml`.
- `.env.example`.
- `schema.sql` y `data.sql`.

Excluye por construcción:

- `.git/`.
- `.env` y cualquier archivo con secretos.
- `uploads/` con fotos cargadas.
- `target/`.
- El enunciado `.docx`.

Verificación: se descomprime en una carpeta limpia, se ejecuta `mvn test` y se comprueba que el ZIP no supere 100 MB. Resultado del Slice 9: **7,6 MB, 131 entradas, 36 tests pasando desde la copia limpia**.

## Verificación post-deploy

### Verificado localmente

- [x] `docker compose up -d --build` levanta MySQL y la app.
- [x] Healthchecks de MySQL y de la app en `healthy`.
- [x] Login con el usuario demo.
- [x] Listado con fotos.
- [x] Alta de un contacto con foto dentro del contenedor; la foto se guarda en `/app/uploads`.
- [x] La app corre con usuario no root.
- [x] Tests y package pasan.
- [x] El ZIP se descomprime y `mvn test` pasa desde la copia limpia.

### Pendiente en VPS

- [ ] `https://contactos.terandigital.com/login` responde por HTTPS.
- [ ] El certificado es válido.
- [ ] La cookie `access_token` es `HttpOnly`, `Secure` y `SameSite=Lax`.
- [ ] La cookie CSRF existe y el formulario la envía.
- [ ] Crear, editar, archivar y restaurar un contacto.
- [ ] Subir una foto y verla en el detalle.
- [ ] Buscar y filtrar.
- [ ] “Cerrar todas las sesiones” invalida la sesión.
- [ ] `noindex` presente.
- [ ] MySQL no está expuesto a Internet.
- [ ] Los logs no muestran contraseñas, tokens ni PII completa.

## Riesgos operativos

- **RAM:** Spring Boot + MySQL pueden quedar justos en 1 GB. Limitar la JVM (`-Xmx384m`) y monitorear.
- **Uploads:** sin backup del volumen, se pierden las fotos.
- **Demo pública:** cualquiera con las credenciales puede editar/archivar. Es aceptable con datos ficticios; si molesta, resetear o crear un usuario de solo lectura.
- **Sin rate limiting:** el login público puede recibir fuerza bruta. Se documenta como mejora; si la demo se ataca, se puede poner el login detrás de un proxy con límite.
- **Secretos:** rotar `CONTACTOS_JWT_SECRET` invalida todas las sesiones; es esperado. No reutilizar el secreto de desarrollo.
