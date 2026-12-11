# AGENTS.md — Instrucciones para agentes de IA

## Contexto

- Proyecto: **Gestor de Contactos**, ejercicio técnico de 72 horas para una práctica/junior de desarrollo.
- Objetivo: monolito web para gestionar clientes y proveedores, con reglas de negocio, seguridad y sesión persistente.
- Stack: Java 21, Spring Boot 3.x, Maven, Thymeleaf, Spring Security, Spring Data JPA, MySQL 8 y H2 para tests.
- Documentación: `docs/01` a `docs/05` y `README.md`.
- El autor defenderá el código en una entrevista. **No agregues código que el autor no pueda explicar.**

## Reglas duras

1. No inventes requisitos, experiencia, datos ni resultados de pruebas. Si falta una decisión, preguntá.
2. La validación del servidor es obligatoria. La validación en pantalla es UX, no seguridad.
3. No subas secretos ni datos personales reales. Usá `.env`/variables de entorno y `.env.example` con placeholders.
4. No cambies el alcance sin registrarlo en `docs/03-decisiones-tecnicas.md`.
5. Commits pequeños con Conventional Commits. No reescribas el historial al final.
6. Cada cambio debe pasar `mvn test` y `mvn -q -DskipTests package`.
7. Si tocás autenticación, esquema, uploads o reglas de negocio, actualizá la documentación en el mismo commit.
8. No agregues dependencias nuevas sin justificar el porqué y actualizar el README.

## Stack y convenciones

- Dominio en español (`Persona`, `Cliente`, `Proveedor`, `Telefono`, `Correo`); infraestructura en inglés (`Service`, `Controller`, `Repository`).
- DTOs con Jakarta Validation (`@Valid`). Errores de formulario en español.
- Fechas con `LocalDateTime`; MySQL `DATETIME`.
- Código explícito antes que magia. Evitar Lombok si oscurece la explicación.
- Comentarios solo para reglas no obvias; no comentar lo evidente.
- Tests de integración con MockMvc y nombres `deberia...`.
- Commits: `feat:`, `fix:`, `docs:`, `test:`, `chore:`, `refactor:`.

## Modelo y reglas

- `Persona` es la base; `Cliente` y `Proveedor` usan herencia `JOINED` con PK compartida.
- Una persona es **cliente o proveedor**, no ambos.
- `Cliente.preferencias` (500, opcional); `Proveedor.empresa` (120, opcional); `Proveedor.productos_servicios` (500, opcional).
- DNI: exactamente 8 dígitos, `CHAR(8)`, único incluso si el contacto está archivado. No validar dígito verificador (fuera de alcance).
- Teléfonos: normalizar antes de validar y guardar solo dígitos.
  - Celular: `^9\d{8}$`.
  - Fijo nacional: 9 dígitos que empiezan con `0`.
  - Lima/Callao: `01` + 7 dígitos; el abonado empieza con 2–8.
  - Provincias: `0` + código de área + 6 dígitos; el abonado empieza con 2–8.
  - Códigos de área válidos: 41–44, 51–54, 56, 61–67, 72–74, 76, 82–84.
  - Aceptar `+51`/`0051`, espacios, guiones y paréntesis. Un fijo de Lima de 7 dígitos se normaliza a `01` + número. Un fijo de provincia de 6 dígitos sin área se rechaza.
- Al menos un teléfono **o** un correo por contacto.
- Correo: `@Email`, máximo 254, minúsculas, único por persona.
- Foto: JPG/PNG, máximo 2 MB, mínimo 200×200, re-codificada a JPEG, nombre UUID, guardada fuera de `static/` y servida por un controller autenticado.
- Borrado lógico: `archivado_en`; la lista por defecto excluye archivados; toggle “Ver archivados”; restaurar; un contacto archivado no se edita. El DNI sigue único.
- Búsqueda: nombres, apellidos, DNI, teléfono y correo. Filtro por tipo. 10 por página. Orden por apellidos y nombres.
- `Usuario` es una entidad separada de `Persona`. Sin registro público; usuario semilla.
- Revocación: `usuario.token_version` + claim `ver`; el filtro compara; “Cerrar todas las sesiones” incrementa la versión.

## Seguridad

- JWT en cookie `HttpOnly`, `Secure` en producción, `SameSite=Lax`, `Path=/`.
- CSRF habilitado, token en cookie `HttpOnly` y hidden input de Thymeleaf (`th:action`).
- BCrypt con strength 12. Nunca SHA-256 para contraseñas.
- CORS **no** se configura: es un monolito mismo origen. No agregar CORS sin un cliente cruzado real.
- `schema.sql` explícito + `ddl-auto=validate`. No usar `ddl-auto=update`.
- Secretos por variables de entorno. `.env` ignorado por Git.
- Uploads: validar contenido real con ImageIO, tamaño y dimensiones; re-codificar; nombre aleatorio; nunca usar el nombre original.
- No loguear contraseñas, tokens, DNI completos ni correos completos.
- Páginas protegidas por el filtro de Spring Security, no por `sec:authorize`. `sec:authorize` solo oculta UI.

## Flujo de trabajo

1. Leer `docs/` y la tarea.
2. Proponer un plan corto. Si cambia alcance, esperar confirmación.
3. Implementar en pasos pequeños.
4. Ejecutar tests y build.
5. Verificar manualmente el flujo afectado.
6. Actualizar docs/README.
7. Commit.

## Comandos

```bash
mvn test
mvn spring-boot:run
mvn clean package
docker compose up -d db
docker compose down
```

## Definition of done

- [ ] Regla implementada en DTO, servicio y base de datos (si aplica).
- [ ] Tests pasan.
- [ ] Build pasa.
- [ ] Documentación actualizada.
- [ ] Commit con mensaje claro.
- [ ] Sin secretos ni PII real.

## Antes de preguntar

- Decisión de producto/alcance: preguntá.
- Detalle técnico reversible: proponé y avanzá.
- Si una regla del enunciado es ambigua, documentá la interpretación y la tensión.
