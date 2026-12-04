# Rediseño visual de Al-Tanto

Este documento explica el rediseño de la **capa de presentación** de Al-Tanto: pasar de las
vistas planas iniciales a una interfaz de tema oscuro tipo *Material*, coherente en todas las
pantallas. Está pensado para la sustentación: dice **qué se hizo, cómo y por qué**, y deja
claro que **no se modificó ninguna lógica de negocio**.

## Contenido

1. [Idea y alcance](#1-idea-y-alcance)
2. [La regla de oro: solo presentación](#2-la-regla-de-oro-solo-presentación)
3. [Decisiones de diseño](#3-decisiones-de-diseño)
4. [Cómo está construido (para que sea mantenible)](#4-cómo-está-construido-para-que-sea-mantenible)
5. [Sistema de estilos reutilizable](#5-sistema-de-estilos-reutilizable)
6. [Qué cambió en cada vista](#6-qué-cambió-en-cada-vista)
7. [Lecciones y puntos a vigilar](#7-lecciones-y-puntos-a-vigilar)

---

## 1. Idea y alcance

El objetivo fue mejorar la experiencia visual sin reescribir la arquitectura. La aplicación
ya tenía una base ideal para esto: **todas las plantillas usan HTML semántico** (`main`,
`table`, `form`, `button`, `h1`...) y casi ninguna clase propia, y **todo el estilo vivía en
un solo archivo** (`static/estilos.css`) más los fragmentos comunes de
`templates/fragments/layout.html`. Eso permitió rediseñar todo tocando, en esencia, esos dos
puntos.

Se rediseñaron **las 17 plantillas existentes** y se añadió el dashboard de inicio. El único
módulo sin rediseñar es el **CU-06 (cierre del mes)**, porque aún no está implementado.

---

## 2. La regla de oro: solo presentación

El rediseño se hizo bajo una restricción estricta, verificable con `git diff`:

- **Se tocó:** `static/estilos.css`, `templates/fragments/layout.html`, las plantillas
  `.html` de cada vista y se añadieron íconos en `static/iconos/`.
- **No se tocó:** ni un archivo `.java`. Ni controladores, ni servicios, ni formularios, ni
  entidades, ni `schema.sql`, ni `data.sql`.
- **Dentro de las plantillas no se tocó** el "cableado" con el backend: los atributos
  `name`, `th:field`, `th:value`, `th:each`, `th:action`, los campos `<input type="hidden">`
  ni la lógica `th:if`/`th:classappend` que ya existía. Solo se reorganizó el marcado
  (contenedores y clases) y se añadió presentación.

**Consecuencia:** el comportamiento de la aplicación es idéntico al de antes. Los formularios
envían exactamente los mismos datos, y las **113 pruebas** siguen pasando sin cambios.

---

## 3. Decisiones de diseño

| Decisión | Qué se eligió | Por qué |
|---|---|---|
| **Tema** | Oscuro tipo *Material admin* | Pedido del equipo; inspirado en un panel de administración de inventario. |
| **Color de acento** | Azul `#2196F3` (Material) | Acento sobrio y legible sobre fondo oscuro. |
| **Tipografía** | Encode Sans (Google Fonts) | Títulos en negrilla (700), cuerpo normal (400). |
| **Navegación** | Barra lateral fija | Más propia de un dashboard que la barra superior inicial. |
| **Inicio** | Dashboard de tarjetas | Una tarjeta por módulo, con ícono y nombre funcional (sin el código del caso de uso). |
| **Cantidades** | Un decimal (`25.0`) | La base guarda 3 decimales; mostrar 1 es más legible para el panadero. Solo cambia la visualización. |
| **Unidades** | Abreviadas (`kg`, `g`, `und`, `paq`) | Más cortas de leer que `KILOGRAMO`. Solo en pantalla; el valor guardado sigue completo. |

Todos los colores se definieron como **variables CSS** (18 en total), lo que dejó el camino
abierto para un futuro tema claro con muy poco esfuerzo (redefinir las variables), aunque por
ahora no se implementó.

---

## 4. Cómo está construido (para que sea mantenible)

**Variables de tema.** En `:root` de `estilos.css` se define la paleta: `--fondo`,
`--superficie`, `--texto`, `--borde`, `--primario`, `--exito`, `--error`, `--aviso`, etc. El
resto del CSS nunca escribe un color suelto: siempre usa `var(--...)`. Cambiar un color del
tema es editar una línea.

**Estilo por etiquetas, no por clases.** El CSS estiliza directamente `table`, `form`,
`button`, `h1`... Así, cualquier vista nueva que use el mismo HTML semántico hereda el
aspecto sin aprender un catálogo de clases. Las clases solo se usan para patrones concretos
(tarjetas, badges, rejillas).

**Layout de dos columnas.** `body` usa CSS *grid*: barra lateral + contenido. La barra, el
`main` y el `footer` ya eran hermanos en todas las vistas, así que el layout se logró sin
tocar la estructura de las plantillas. En pantallas estrechas la barra pasa arriba
(responsive).

**Fragmentos Thymeleaf reutilizables** (en `fragments/layout.html`): piezas que centralizan
reglas de presentación en un solo lugar.

---

## 5. Sistema de estilos reutilizable

Quien implemente el **CU-06** debe reutilizar estas piezas para que su pantalla salga
consistente sin inventar estilos.

### Fragmentos (en `fragments/layout.html`)

| Fragmento | Resultado | Uso |
|---|---|---|
| `head(titulo)` | `<head>` con la fuente y el CSS | Al inicio de cada vista. |
| `navbar` | Barra lateral con enlaces y resaltado de la sección activa | En cada vista. |
| `footer` | Pie de página | En cada vista. |
| `unidad(texto)` | `kg`, `g`, `und`, `paq` (o el texto si no la conoce) | Mostrar una unidad abreviada. |
| `cantidad(valor)` | `25.0` (o "No disponible" si es null) | Mostrar una cantidad de inventario. |
| `cantidadUnidad(valor, unidad)` | `25.0 kg` | Cantidad con su unidad. |
| `cantidadPorDia(valor, unidad)` | `25.0 kg/día` | Consumo diario. |

La regla "una cantidad se muestra con un decimal" y el mapeo de abreviaturas viven **solo**
en estos fragmentos: si mañana se cambia a 2 decimales, se edita en un único sitio.

### Clases CSS

| Clase | Para qué |
|---|---|
| `.sidebar` | Barra lateral. |
| `.dashboard`, `.tarjeta` | Rejilla de tarjetas de la página de inicio. |
| `.campos-grid`, `.campo` | Formulario en rejilla de 2 columnas (label + input apilados). |
| `.acciones` | Barra de botones al pie de un formulario (primario + enlaces). |
| `.boton-secundario` | Botón/enlace de acción secundaria (tono neutro). |
| `.cabecera-pagina` | Título a la izquierda + acción a la derecha. |
| `.stats`, `.stat` | Tarjetas de resumen ("cifras clave"). |
| `.clave-valor` | Tabla de dos columnas (etiqueta a la izquierda, dato a la derecha). |
| `.badge` + `.badge-ok` / `.badge-borrador` | Etiqueta de estado (conciliación). |
| `.badge-vende` / `.badge-insumo` | Tipo de artículo en la conciliación. |
| `.badge-critico` / `.badge-alerta` / `.badge-normal` | Nivel de alerta de un insumo. |
| `.fila-critico` / `.fila-alerta` | Tiñe una fila de la tabla según su nivel. |
| `.col-nombre` / `.col-cantidad` / `.col-unidad` | Anchos y alineación de columnas de tabla. |
| `.nota` | Bloque de ayuda contextual. |
| `.no-aplica` | Celda de un dato que no aplica (muestra "—"). |
| `.sobrecosto` | Tarjetas que destacan el sobrecosto de una compra de emergencia. |
| `.celda-recibida` | Input + botón "Igualar a pedido" en una fila. |
| `.form-plano` | Un `<form>` que solo envuelve botones y no debe verse como tarjeta. |

---

## 6. Qué cambió en cada vista

| Vista | Cambios de presentación |
|---|---|
| `index.html` | Dashboard: lista de módulos reemplazada por tarjetas con ícono, nombre funcional y enlace. |
| `fragments/layout.html` | Barra superior → barra lateral; carga de la fuente; fragmentos de cantidad y unidad. |
| `conciliacion/nueva.html` | Cabecera en rejilla; nota explicativa; badge por fila ("Se vende" / "Insumo"); "—" donde no aplica el vendido; botón visible a historial; barra de acciones. |
| `conciliacion/resumen.html` | Cabecera como tarjetas; estado como badge de color; barra de acciones. |
| `conciliacion/historial.html` | Estado como badge; columna de ventas alineada. |
| `inventario/alertas.html` | Estado como badge de 3 colores (crítico/alerta/normal); fila teñida por nivel; columnas alineadas; columna de nombre más ancha. |
| `produccion/nueva-tanda.html` | Cabecera en rejilla; tabla de insumos alineada; barra de acciones. |
| `produccion/resumen.html` | Cifras clave en tarjetas; datos en tabla clave-valor; tabla de insumos coherente con el formulario. |
| `recepcion/pendientes.html` | "Recibir pedido" como botón; lista vacía como nota. |
| `recepcion/recibir.html` | Cabecera en tarjetas; tabla alineada; input + botón "Igualar a pedido" agrupados; barra de acciones. |
| `recepcion/emergencia.html` | Campos en rejilla; nota; barra de acciones. |
| `recepcion/emergencia-revisar.html` | Sobrecosto en tarjetas destacadas; resto en tabla clave-valor; barra de acciones. |
| `recepcion/emergencia-resumen.html` | Igual que revisar: sobrecosto en tarjetas + tabla clave-valor. |
| `facturas/nueva.html` | Factura y pago inicial en rejilla; barra de acciones. |
| `facturas/pago-nuevo.html` | Datos de la factura como tarjetas; formulario en rejilla; barra de acciones. |
| `facturas/resumen.html` | Datos y saldo en tabla clave-valor; pagos con valor alineado; acciones agrupadas. |
| `facturas/historial.html` | Cabecera con botón "Registrar factura"; selector en rejilla; columnas de valores alineadas. |

---

## 7. Lecciones y puntos a vigilar

Puntos técnicos que surgieron y conviene recordar para el mantenimiento:

1. **Las pruebas protegen textos de la interfaz.** Varias pruebas (`MockMvc`) verifican
   cadenas exactas del HTML. Durante el rediseño, tres cambios las habrían roto y fueron
   corregidos:
   - El botón **"Igualar a pedido"** no puede acortarse: una prueba verifica ese texto.
   - El sobrecosto **"25.00 %"** debe quedar como un texto contiguo.
   - El **saldo** de una factura se verifica como celda `<td>59999.50</td>`, así que debe
     mostrarse dentro de una celda de tabla, no solo en una tarjeta.
   Por eso, tras cada cambio visual se corre `./mvnw test`.

2. **`#httpServletRequest` no está disponible en esta versión de Spring Boot.** El primer
   intento de resaltar el enlace activo con esa variable rompía todas las páginas (error
   500). Se resolvió con un script en el navegador que lee la URL, sin tocar el backend.

3. **Las plantillas Thymeleaf se cachean.** Un cambio en un `.html` no se refleja hasta
   reiniciar la aplicación (a diferencia del CSS, que es estático y basta con recargar el
   navegador).

4. **La base de datos de desarrollo es de archivo.** `data.sql` solo carga datos si las
   tablas están vacías. Para volver a los datos de ejemplo hay que detener la app y borrar la
   carpeta `data/`. Esto afecta solo el entorno local; no toca el código ni el repositorio.
