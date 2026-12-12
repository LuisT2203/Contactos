# 01 — Alcance y funcionalidades

## Contexto

Una pequeña empresa guarda clientes y proveedores en hojas de cálculo. Se pierden datos, hay contactos duplicados y cualquier persona con acceso al archivo puede ver todo. Necesita un sistema web sencillo para centralizar la información y controlar quién entra.

## Objetivo

Construir un monolito web, con pantallas y servidor en un solo proyecto, que permita gestionar contactos (clientes y proveedores) con reglas de negocio aplicadas en el servidor, autenticación persistente y medidas de seguridad proporcionales al ejercicio.

## Actores

| Actor | Descripción |
|---|---|
| Usuario registrado | Persona con cuenta creada por el administrador del sistema. Puede iniciar sesión y gestionar contactos. |
| Visitante anónimo | Persona sin sesión. Solo puede ver el login; cualquier otra ruta lo redirige al login. |

No hay registro público, roles diferenciados ni autoservicio de cuentas en este alcance.

## Alcance incluido

### Autenticación y sesión

- **RF01 — Iniciar sesión** con email y contraseña.
- **RF02 — Cerrar sesión** en el navegador actual.
- **RF03 — Cerrar todas las sesiones** del usuario, invalidando los tokens emitidos antes de la acción.
- Sesión persistente al recargar la página y al volver al día siguiente, hasta el cierre de sesión o la expiración.
- Páginas protegidas: sin cookie válida no se renderiza ninguna vista interna.
- Login con errores genéricos (“Email o contraseña incorrectos”) para no revelar qué dato falló.

### Contactos

- **RF04 — Listar y buscar** contactos por nombres, apellidos, número de documento, teléfono o correo.
- **RF05 — Crear** un contacto con nombres, apellidos, documento (tipo + número), foto, al menos un teléfono o correo y el subtipo elegido.
- **RF06 — Ver** el detalle de un contacto, incluidos sus teléfonos, correos, foto y datos del subtipo.
- **RF07 — Editar** un contacto activo.
- **RF08 — Archivar** un contacto (borrado lógico).
- **RF09 — Restaurar** un contacto archivado.
- **RF10 — Subir o reemplazar la foto** del contacto.
- **RF11 — Filtrar** por tipo (cliente/proveedor) y paginar los resultados.
- **RF12 — Ver archivados** mediante un toggle explícito; la lista normal no los muestra.

### Documento de identidad

- Un documento por contacto, con tipo y número.
- Tipos: DNI (8 dígitos), CE (9–12 alfanumérico), pasaporte (6–12 alfanumérico) y documento único (4–20 alfanumérico).
- La unicidad es por `(tipo_documento, numero_documento)`, incluidos los archivados.
- El mismo número puede existir en tipos distintos (por ejemplo, DNI y CE).
- El número se guarda como texto para conservar ceros a la izquierda.

### Subtipos

- **Cliente**: campos comunes + `preferencias` (texto libre, 500 caracteres, opcional) para registrar qué suele pedir o cómo prefiere que lo contacten.
- **Proveedor**: campos comunes + `empresa` (120 caracteres, opcional) y `productos_servicios` (texto libre, 500 caracteres, opcional).
- Una persona es cliente **o** proveedor, no ambos. El formulario muestra los campos del subtipo elegido y el servidor ignora los del otro.

### Reglas transversales

- Documento único por tipo y número, incluso entre contactos archivados. El mismo número puede existir en tipos distintos.
- Teléfonos normalizados y validados según el formato peruano.
- Al menos un teléfono o un correo por contacto.
- Correos válidos y únicos globalmente: un correo pertenece a un solo contacto.
- Foto obligatoria al crear; al editar se conserva si no se sube una nueva.
- Validaciones en DTO, servicio y base de datos.
- Errores de formulario en español, junto al campo correspondiente.

### Extras agregados por decisión del programador

| Extra | Por qué |
|---|---|
| Documento único por tipo | Permite clientes peruanos y extranjeros sin atarlos al DNI; el tipo + número evita ambigüedad. |
| Campos propios de cliente/proveedor | Le dan sentido a la herencia y al caso de uso; sin ellos los subtipos serían cáscaras vacías. |
| Borrado lógico con restauración | Evita pérdida accidental y permite explicar el costo de la unicidad del documento. |
| Búsqueda por todos los campos + filtro + paginación | Es el uso real de una agenda de contactos; “buscar” ya estaba en el enunciado. |
| 6 tests de integración | Demuestran las reglas críticas y la seguridad, y se pueden explicar en la entrevista. |
| Seed de 6 contactos ficticios con avatares generados | El ZIP y la demo arrancan con datos utilizables sin cargar todo a mano; no se usan datos reales. |
| “Cerrar todas las sesiones” con versión de token | Mitiga el riesgo de un JWT robado que sigue vivo hasta expirar. |
| Demo en VPS | Permite que el evaluador pruebe el sistema además de leer el ZIP. |
| Timestamps de creación/actualización | Auditoría mínima y orden de la lista. |

## Fuera de alcance

- Registro público, verificación de email, recuperación de contraseña, 2FA.
- Roles y permisos diferenciados; todos los usuarios registrados tienen el mismo nivel.
- Multi-empresa o aislamiento por tenant.
- Dashboard, gráficos, exportación CSV o importación desde Excel.
- Entidad `Empresa`/RUC, catálogo de productos, stock, precios o historial de ventas.
- Múltiples direcciones por contacto.
- Borrado definitivo desde la UI, papelera separada o purga automática.
- Auditoría detallada de cambios (quién cambió qué campo).
- API REST para una SPA o aplicación móvil.
- Búsqueda por voz, autocompletado o geolocalización.
- Rate limiting y bloqueo por intentos fallidos (riesgo documentado; mejora futura).
- Validación específica de CE/pasaporte y dígito verificador del DNI.
- Envío de correos.
- Backups automáticos.

## Casos de uso principales

1. **Entrar**: el usuario abre `/login`, ingresa email y contraseña, recibe la cookie de sesión y es redirigido a la lista.
2. **Buscar**: escribe “quispe” o un número de documento y ve los contactos que coinciden; puede filtrar por tipo.
3. **Crear cliente**: completa datos, agrega un teléfono y un correo, sube una foto y guarda. El sistema valida documento, teléfonos y medios de contacto.
4. **Crear proveedor**: igual, pero con empresa y productos/servicios.
5. **Editar**: cambia un teléfono o la foto; si el documento ya existe en otro contacto del mismo tipo, ve un error claro.
6. **Archivar**: el contacto desaparece de la lista normal; aparece con “Ver archivados” y se puede restaurar.
7. **Cerrar todas las sesiones**: el usuario invalida sus tokens; la sesión actual también cae y vuelve al login.
8. **Sesión vencida**: al intentar una ruta interna sin cookie válida, el sistema redirige al login.

## Criterios de aceptación

| Escenario | Resultado esperado |
|---|---|
| Crear dos contactos con el mismo documento y tipo | El segundo se rechaza con error de negocio; la base no queda inconsistente. |
| Crear un DNI y un CE con el mismo número | Se permite; son tipos de documento distintos. |
| Crear dos contactos con el mismo correo | Se rechaza; un correo pertenece a un solo contacto. |
| Crear un contacto sin teléfono ni correo | Se rechaza en el servidor. |
| Guardar un DNI de 7 dígitos o un CE de 8 caracteres | Se rechaza con mensaje de formato. |
| Guardar un celular de 8 dígitos o que no empieza con 9 | Se rechaza con mensaje de formato. |
| Guardar un fijo de Lima sin código de área | Se normaliza a `01` + número si tiene 7 dígitos. |
| Guardar un fijo de provincia de 6 dígitos sin área | Se rechaza y se pide el código de área. |
| Subir un archivo de 3 MB o un PDF renombrado a `.jpg` | Se rechaza; no se guarda. |
| Acceder a `/contactos` sin sesión | Redirección al login. |
| Archivar un contacto | Desaparece de la lista normal; se puede restaurar; el documento sigue ocupado. |
| Reutilizar el documento de un contacto archivado | Se rechaza y se sugiere restaurar el contacto existente. |
| Cerrar todas las sesiones | El token anterior deja de autenticar; un login nuevo funciona. |

## Supuestos

- La empresa es una sola; no hay separación por sucursal ni tenant.
- Los contactos son personas naturales; la empresa del proveedor es un dato de texto, no una entidad.
- El sistema se usa en Perú; DNI y teléfonos siguen el formato peruano; CE, pasaporte y documento único usan reglas amplias de longitud y alfabeto.
- Las fotos son de personas o logos simples; no se procesan documentos de identidad.
- El volumen esperado es bajo (cientos o pocos miles de contactos), por lo que un monolito y MySQL alcanzan.
- El deploy de demo usa datos ficticios; no se cargan datos reales de clientes.

## Glosario

- **Contacto**: persona registrada como cliente o proveedor.
- **Documento único**: documento de identidad compuesto por tipo + número; no es un tipo literal, sino la regla de unicidad por tipo.
- **Medio de contacto**: teléfono o correo.
- **Archivado**: contacto con `archivado_en` distinto de null; no aparece en la lista normal.
- **Token de acceso**: JWT firmado que identifica al usuario.
- **Versión de token**: contador por usuario que invalida tokens emitidos antes de un cambio de seguridad.
- **Seed**: datos ficticios que se cargan solo si la base está vacía.
