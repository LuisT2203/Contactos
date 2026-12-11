# 05 — Despliegue y demo

## Objetivo

El ejercicio pide un repositorio y un ZIP. Como extra, la misma versión se publica en un VPS para que el evaluador pueda probarla sin instalar nada.

- Demo: `https://contactos.terandigital.com` (pendiente de despliegue).
- Datos: ficticios. No se cargan datos reales de clientes.
- Acceso: usuario demo indicado en el README.

## Local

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

Copiar `.env.example` a `.env` y completar. La aplicación carga `.env` en desarrollo; en producción se usan variables del panel.

### Ejecutar

```bash
mvn spring-boot:run
```

## Imagen Docker

Dockerfile multi-stage previsto:

```dockerfile
# Build
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package

# Runtime
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 appuser \
    && mkdir -p /app/uploads \
    && chown -R appuser:appuser /app
COPY --from=build /build/target/*.jar app.jar
USER appuser
EXPOSE 8080
ENV JAVA_OPTS="-Xms128m -Xmx384m"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

Notas:

- El contenedor corre con usuario no root.
- `/app/uploads` es un volumen persistente.
- La JVM se limita para no comerse la RAM del VPS.
- El healthcheck se puede agregar con `curl` o con Spring Actuator; si se agrega Actuator, restringir sus endpoints.

## Docker Compose local

Servicios previstos:

- `db`: MySQL 8, volumen `mysql_data`, base `contactos`, usuario `contactos`.
- `app`: build del Dockerfile, puerto `8080`, variables desde `.env`, volumen `uploads_data`.

El objetivo es que `docker compose up -d` levante todo y el evaluador pueda entrar a `http://localhost:8080`.

## Easypanel (VPS)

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
- `noindex` en el layout y/o cabecera `X-Robots-Tag: noindex`.
- Banner de “Demo con datos ficticios”.
- Credenciales demo en el README; cambiarlas si se quiere limitar el acceso.
- Si la demo se llena de basura, se puede reiniciar la base y volver a sembrar.

### Backups

- Dump de MySQL programado (`mysqldump` o el backup del panel).
- Snapshot o backup del volumen de uploads.
- Probar un restore antes de confiar en el backup.

## ZIP de entrega

Incluir:

- Código fuente (`src/`, `pom.xml`, `mvnw`, `.mvn/` si se usa wrapper).
- `README.md`, `AGENTS.md`, `docs/`.
- `Dockerfile`, `docker-compose.yml`.
- `.env.example`.
- `schema.sql` y `data.sql`.

Excluir:

- `target/`.
- `.env` y cualquier archivo con secretos.
- `uploads/` con fotos cargadas.
- `.git/` (el ZIP no necesita el historial; el repo sí).
- Dependencias descargadas.

Verificar que el ZIP no supere 100 MB y que `mvn test` funcione desde una copia limpia.

## Verificación post-deploy

- [ ] `https://contactos.terandigital.com/login` responde por HTTPS.
- [ ] El certificado es válido.
- [ ] Login con el usuario demo.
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
