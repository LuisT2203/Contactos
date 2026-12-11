# 06 — Diseño de UI

## Dirección visual

**Editorial cálido.** La app se siente como una agenda/ledger impreso en papel de algodón: cálida, legible y humana, no como un dashboard SaaS genérico. La referencia se generó con Stitch y se reconstruye en Thymeleaf + Bootstrap + CSS propio.

- Papel cálido, tinta profunda y acento terracota.
- Newsreader para títulos; Public Sans para cuerpo y datos.
- Navegación superior, sin sidebar.
- Líneas finas, radios de 8–12px, sombras muy sutiles.
- Textura de papel apenas perceptible.
- Nada de gradientes morados, glassmorphism ni tarjetas genéricas.

## Proyecto Stitch

- Título: **Gestor de Contactos — Editorial**
- ID: `projects/1388113553735167484`
- Design system: `assets/0af0089c3c0145c98c28f7350d1a7bff`
- Modo: desktop 1440px, light mode.
- Screenshots: [`docs/design/`](design/)

El HTML que devuelve Stitch usa Tailwind por CDN, Google Fonts y Material Symbols. **No se copia**: se usa solo como referencia visual. La implementación es propia, con Bootstrap por WebJar, fuentes locales, SVG inline y CSP cerrada.

### Proyecto descartado

Existía un proyecto previo, **Gestor de Contactos Empresarial** (`projects/5625293110159914873`), con dos pantallas en azul/material (Andika, Slabo 27px, Spline Sans Mono). Se revisó y se descartó porque no coincidía con el brief editorial cálido aprobado. No se borró: queda como referencia histórica.

## Design system

### Paleta

| Token | Hex | Uso |
|---|---|---|
| `--paper` | `#F4EFE6` | Fondo principal |
| `--surface` | `#FBF8F2` | Tarjetas, tablas, formularios |
| `--ink` | `#1D1A16` | Texto principal |
| `--muted` | `#6B6257` | Texto secundario |
| `--line` | `#D8CFC1` | Bordes y divisores |
| `--accent` | `#B24A2F` | Terracota: botón primario, enlaces, foco |
| `--accent-strong` | `#8E3722` | Hover/active del acento |
| `--success` | `#2F6B4F` | Cliente, estados positivos |
| `--danger` | `#A33A2A` | Errores, archivar |
| `--warning` | `#795606` | Avisos |

Contraste verificado (WCAG AA para texto normal, 4.5:1):

| Par | Ratio |
|---|---|
| Ink / paper | 15.13 |
| Muted / paper | 5.22 |
| Ink / surface | 16.35 |
| Blanco / accent | 5.37 |
| Blanco / success | 6.29 |
| Blanco / danger | 6.57 |
| Accent / paper | 4.69 |
| Muted / surface | 5.64 |

### Tipografía

- **Newsreader** (serif editorial) para `h1`, `h2`, títulos de sección y números grandes.
- **Public Sans** (sans) para cuerpo, labels, tablas, botones y mensajes.
- Cuerpo base: 16px / 1.5.
- Labels: 12–13px, mayúsculas, tracking leve.
- Display: 40–56px según pantalla.
- Datos de documento: Public Sans con `font-variant-numeric: tabular-nums` o una monoespaciada del sistema para lectura.
- Las fuentes se sirven localmente desde `src/main/resources/static/fonts/` (WOFF2 + licencia OFL). Nada de Google Fonts en runtime.

### Espaciado y forma

- Escala: 4, 8, 12, 16, 24, 32, 48, 64.
- Ancho máximo: 1200–1280px.
- Radios: 8px en inputs/botones; 12px en tarjetas.
- Bordes: 1px `--line`.
- Sombra: `0 1px 2px rgba(29,26,22,.06), 0 8px 24px rgba(29,26,22,.04)`.
- Foco: `outline: 2px solid var(--accent); outline-offset: 2px`.

### Componentes

- **Navbar:** wordmark “Contactos”, email del usuario, “Cerrar todas las sesiones”, “Salir”.
- **Encabezado editorial:** eyebrow, título Newsreader, subtítulo y acción primaria.
- **Buscador:** input amplio con icono SVG y placeholder “Buscar por nombre, documento, teléfono o correo”.
- **Chips:** Todos / Clientes / Proveedores; estado activo con fondo terracota suave.
- **Toggle:** “Ver archivados”.
- **Tabla ledger:** foto circular 40px, nombre, documento (tipo + número), badge de tipo, teléfono, correo, acciones de texto. Hover `#F0E8DC`.
- **Badges:** Cliente (musgo suave), Proveedor (terracota suave), Archivado (neutro).
- **Paginación:** “Mostrando 1–10 de 24”, Anterior / páginas / Siguiente.
- **Ficha de detalle:** retrato 120px, datos en dos columnas, tarjetas de teléfonos/correos/perfil.
- **Formulario:** tres secciones numeradas (Identidad, Contacto, Perfil), dropzone de foto con preview, filas dinámicas de teléfonos/correos, errores inline y resumen.
- **Estados:** vacío, error, archivado, guardado.

### Movimiento

- Entrada de página con fade/translate sutil y stagger corto.
- Hover de fila y botones.
- `prefers-reduced-motion: reduce` desactiva animaciones.
- Sin animaciones que bloqueen la lectura.

## Pantallas

| # | Pantalla | Screenshot | Screen ID |
|---|---|---|---|
| 1 | Lista / agenda | `docs/design/01-lista.png` | `projects/1388113553735167484/screens/10109c52b90648a3b6c3664730635488` |
| 2 | Login | `docs/design/02-login.png` | `projects/1388113553735167484/screens/dafbfe332bbd4a7b98ce46993fa848da` |
| 3 | Detalle | `docs/design/03-detalle.png` | `projects/1388113553735167484/screens/ed778c795c204372adbba519d06a50b3` |
| 4 | Formulario | `docs/design/04-formulario.png` | `projects/1388113553735167484/screens/9af4fd80ae444666a6d042a3338c48ab` |
| 5 | Archivados | `docs/design/05-archivados.png` | `projects/1388113553735167484/screens/c2271416ae554de68326993e062816a6` |

## Prompts usados

Los prompts completos están en el historial de la sesión; el resumen es:

1. **Lista:** navbar, encabezado editorial, buscador, chips, toggle de archivados, tabla ledger, badges, paginación, responsive y accesibilidad.
2. **Login:** composición asimétrica, panel editorial, tarjeta de acceso, error de ejemplo, credenciales demo, sin registro ni recuperación.
3. **Detalle:** retrato, ficha de información, teléfonos, correos, perfil de cliente/proveedor, banner de archivado.
4. **Formulario:** tres secciones, tipo de documento + número, foto, teléfonos/correos dinámicos, perfil condicional, errores inline.
5. **Archivados:** misma tabla con badge y restaurar, banner de documento reservado, sin editar.

## Qué se mantuvo y qué se cambió

### Se mantuvo

- Paleta cálida, Newsreader + Public Sans, navegación superior, tabla ledger, ficha de detalle y formulario por secciones.
- Jerarquía editorial, mucho aire, bordes finos y badges suaves.
- Copy en español y estructura de datos del dominio.

### Se cambió

- **Tailwind CDN → Bootstrap WebJar + CSS propio.** La CSP no permite CDNs y el CSS generado no es mantenible para el equipo.
- **Google Fonts → fuentes locales.** Newsreader y Public Sans se descargan y sirven desde `static/fonts/`.
- **Material Symbols → SVG inline.** Menos dependencias y control de accesibilidad.
- **HTML estático → Thymeleaf.** `th:each`, `th:field`, `th:errors`, fragments y CSRF con `th:action`.
- **Tabla desktop → cards en mobile.** La tabla se apila; el formulario pasa a una columna.
- **Retratos de ejemplo → placeholders abstractos o avatares generados.** No se usan fotos reales.
- **Estados dinámicos:** el diseño de Stitch es estático; los estados de error, vacío, guardado y archivado se completan en la implementación.

## Accesibilidad

- Contraste AA verificado (tabla de arriba).
- Labels visibles y asociados con `for`/`id`.
- Foco visible en todos los interactivos.
- Navegación por teclado: navbar, tabla, paginación, formulario y dropzone.
- Errores con `aria-describedby` y `role="alert"` en el resumen.
- No se usa color como único indicador: los badges tienen texto.
- Targets de 44px en mobile.
- `prefers-reduced-motion`.
- Tabla con `<caption>`/encabezados `th` y `scope`.
- En mobile, las cards mantienen el orden lógico de lectura.

## Responsive

- **Desktop ≥ 1200px:** layout de 1200–1280px, tabla completa, detalle en dos columnas.
- **Tablet 768–1199px:** tabla con columnas prioritarias; detalle en una columna.
- **Mobile < 768px:** navbar compacta, tabla convertida en cards, formulario en una columna, botones full-width, paginación simplificada.

## CSP y fuentes

CSP prevista:

```text
default-src 'self';
img-src 'self' data:;
style-src 'self';
script-src 'self';
font-src 'self';
frame-ancestors 'none';
base-uri 'self';
form-action 'self';
```

- Sin `unsafe-inline`.
- Sin CDNs.
- Bootstrap y fuentes se sirven desde el propio origen.
- El JS de filas dinámicas y preview de foto va en un archivo externo.

## Implementación en Thymeleaf

- `layout.html` con fragments de `head`, navbar, flash y footer.
- `login.html`, `contactos/lista.html`, `contactos/detalle.html`, `contactos/formulario.html`, `contactos/archivados.html`.
- `th:each` para filas, teléfonos y correos.
- `th:field` + `th:errors` para el formulario; errores inline.
- `th:action` para que Thymeleaf agregue el hidden de CSRF.
- `th:classappend` para badges y estados.
- Foto: dropzone con preview local; el archivo se envía en el `multipart/form-data`.
- Filas dinámicas: `<template>` + JS externo; sin frameworks.
- Iconos: SVG inline en fragments.

## Verificación

- [ ] Los 5 screenshots existen y se corresponden con las pantallas.
- [ ] La paleta y las fuentes implementadas coinciden con los tokens.
- [ ] Contraste AA en texto normal y botones.
- [ ] Foco visible y navegación completa por teclado.
- [ ] Sin requests a CDNs ni Google Fonts.
- [ ] Tabla legible en desktop y cards en mobile.
- [ ] Formulario usable en 390px sin scroll horizontal.
- [ ] Errores inline y resumen accesibles.
- [ ] `prefers-reduced-motion` respetado.
- [ ] La UI final se parece a la referencia sin copiar el HTML.

## Limitaciones

- Stitch genera una imagen estática; los estados dinámicos (error, vacío, guardado, archivado) se diseñan en la implementación.
- El HTML de Stitch no es accesible ni CSP-friendly por defecto; se reescribe.
- La referencia no reemplaza la prueba con usuarios reales; el alcance es un ejercicio.
