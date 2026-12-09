# Hito 4: plan, responsables y trazabilidad

Este documento une los dos documentos de la Entrega 4 con el backlog de GitHub y con el
código. Si algo cambia en uno de esos lugares, se actualiza aquí.

- [Compromiso de desarrollo (PDF)](Proy.%20Al%20tanto%20-%20Entrega%204.pdf): el
  documento formal entregado. Sprint 1: 21/10/2026 a 04/11/2026.
- [Plan de trabajo (PDF)](Plan%20-%20Entrega%204.pdf): el plan interno por fases y
  responsables (sección 2).

Guía de implementación acordada: repositorio de referencia del curso
<https://github.com/LeonardoDelgado1905/sweng1-proyecto-referencia>.

---

## 1. Alcance del Sprint 1 (= Hito 4)

El milestone **Sprint 1** de GitHub corresponde a este hito. Incluye las 4 historias
comprometidas en la Entrega 2 (tabla 3, backlog):

| Issue | Historia | Responsable | GitHub |
|---|---|---|---|
| #2 | CU-01-HU-01: Digitar lo vendido y lo contado del día | Juan Pablo Gómez | `jugomezcr` |
| #3 | CU-01-HU-02: Ver las diferencias y confirmar la conciliación | Juan Pablo Gómez | `jugomezcr` |
| #5 | CU-02-HU-01: Ver los insumos en alerta | Pedro Correa | `pedroerjes` |
| #8 | CU-03-HU-01: Registrar la harina pesada, las unidades obtenidas y los insumos gastados | Brayan Nikolás Gallo | `NikkoWebDev` |

Cada caso de uso tiene un solo responsable para su épica y todas sus historias, en todos
los sprints:

| Caso de uso | Responsable | Issues |
|---|---|---|
| CU-01 Conciliar el día | Juan Pablo Gómez (`jugomezcr`) | #1, #2, #3 |
| CU-02 Generar el pedido ante una alerta | Pedro Correa (`pedroerjes`) | #4, #5, #6 |
| CU-03 Registrar una tanda de producción | Brayan Nikolás Gallo (`NikkoWebDev`) | #7, #8, #9 |
| CU-04 a CU-06 | Repartidos por historia desde el Sprint 2; CU-06 por capas según [`INGESOFT_PLANFINAL.pdf`](../hito-5/INGESOFT_PLANFINAL.pdf) | #10 a #18 |

Las historias de los Sprint 2 y 3 siguen en *To Do*.

## 2. Plan por fases

| Fase | Pasos | Responsable | Estado |
|---|---|---|---|
| 1. Infraestructura base | 1–3: Spring Boot 4 / Java 21 / `mvnw`, H2 en archivo `./data/altanto.mv.db`, Thymeleaf + HTML plano con `static/estilos.css` (Tailwind se quitó para simplificar, ver 3.2) | Julián Sánchez (`Julsanchezc`) | Hecho |
| 2. Persistencia | 4–5: `schema.sql` y `data.sql` (Pedro Correa, `pedroerjes`). 6–7: entidades JPA y repositorios (Leonardo Betancur, `BETAPANDERETA`) | Pedro y Leonardo | Hecho (PR #19). Ver [persistencia-jpa-y-repositorios.md](persistencia-jpa-y-repositorios.md) |
| 3. Historias de usuario | 8–9: CU-01-HU-01 y CU-01-HU-02 (rama `feat/C1H1`). 10: CU-02-HU-01 (Pedro). 11: CU-03-HU-01 (Brayan Nikolás) | Juan Pablo, Pedro y Brayan Nikolás | 8–9 implementados y probados, ver [conciliacion-cu01.md](conciliacion-cu01.md). 10–11 pendientes |
| 4. Verificación y cierre | 12: `./mvnw spring-boot:run` arranca sin errores. 13: mover #2, #3, #5 y #8 a *In Review* o *Done*. 14: todos con commits significativos | Todo el equipo | Pendiente |

> **Paso 12, ya corregido:** `data.sql` usaba `INSERT` simples y, como la base es un
> archivo, el segundo arranque fallaba por llave primaria duplicada. Ahora cada bloque
> usa `WHERE NOT EXISTS`, el mismo patrón del repositorio de referencia.

## 3. Trazabilidad entre los hitos y el código

La **Entrega 2** es la fuente de verdad de los requisitos: casos de uso, historias y
criterios de aceptación, copiados textualmente en los issues de GitHub. La **Entrega 3**
propuso un diseño más amplio. Para este incremento se adaptó al plan de la Entrega 4 y
al repositorio de referencia, como se ve en esta tabla:

| Entrega 3 (diseño) | Implementación (Hito 4) | Razón |
|---|---|---|
| PostgreSQL 3FN | H2 en modo archivo | El plan de la Entrega 4 (paso 2) fija H2. El esquema conserva 3FN, `NUMERIC` para cantidades y dinero, y llaves foráneas. |
| 4 capas (presentación, aplicación, dominio, persistencia) más una capa transversal | 3 paquetes: `presentacion` (`controlador`, `formulario`), `negocio` (`servicio` con `@Transactional`, `calculo`, `dto`, `excepcion`) y `persistencia` (`entidad`, `repositorio`) | Son las 3 capas del repositorio de referencia, con subpaquetes por tipo de clase. Los servicios de `negocio` cumplen el papel de la capa de aplicación. A diferencia del repositorio de referencia, las entidades `@Entity` están en `persistencia/entidad` (junto a lo que crea y consulta las tablas) y no en `negocio`; ver `docs/arquitectura.md`. |
| `ConciliacionTurno` con `TipoTurno` y efectivo contado | `ConciliacionDiaria`: una por fecha, con el total del reporte Z | La Entrega 2 define la conciliación **por día** (extensión 1a). Además, efectivo vs. billeteras queda *fuera por ahora* (Entregas 1 y 2). |
| Consumo teórico por `Receta` | La salida de cada artículo = lo vendido (el consumo en tandas se aplazó, ver 3.2) | Recetas y rendimiento calculado quedan *fuera por ahora* (Entrega 1, tabla 1). |
| `AjusteInventario` (mermas) | No se implementa. La diferencia queda registrada por artículo | Las mermas quedan *fuera por ahora* (Entregas 1 y 2). |
| `Insumo` con herencia `MateriaPrima` / `ProductoReventa` (TPH) | `Articulo` con la columna `tipo_articulo` (`INSUMO` / `PRODUCTO_VENTA`) | Es la misma tabla única (TPH) que propone la Entrega 3, pero sin la herencia en Java. |
| `PedidoReabastecimiento`, `EstadoPedido`, `PackagingRounder` | Sprint 2 (CU-02-HU-02) | No pertenecen al Sprint 1. |
| `BusinessRuleException` | Excepciones de negocio propias en `negocio/excepcion/` | Mismo principio de la Entrega 3: los errores de negocio se expresan con excepciones con nombre. |

### 3.1 Compromiso de la Entrega 4 frente al código

El compromiso de desarrollo (PDF) se redactó antes de construir el incremento. Estas son
las diferencias con lo que realmente se construyó:

| Compromiso E4 | Implementación | Razón |
|---|---|---|
| Spring Boot 3.3.x | Spring Boot **4.1.2** (`pom.xml`) | Es la versión que se configuró en la Fase 1. Cumple igual la restricción de la cátedra: Spring Boot con servidor embebido y Java 21. |
| Arquitectura en 4 capas | 3 paquetes por capas | Ver la tabla anterior. Es la estructura del repositorio de referencia. |
| 7 tablas en el esquema | 9 tablas en `schema.sql` | Se agregaron `productos_venta_config` y `alertas_reabastecimiento` al construir la Fase 2. |
| Entidades `ReporteZ`, `ConciliacionTurno`, `Insumo` | `ConciliacionDiaria` (con el total del reporte Z), `DetalleConciliacion`, `Articulo` | Nombres reales: sección 2.1 de [persistencia-jpa-y-repositorios.md](persistencia-jpa-y-repositorios.md). |
| CU-01: capturar el "turno" y el "efectivo en caja" | Conciliación por **día**, con el total del reporte Z | La Entrega 2 define la conciliación por día (extensión 1a). Efectivo vs. billeteras queda *fuera por ahora* (Entregas 1 y 2). |
| Recetas en `data.sql` y mermas teóricas | No se implementan | Recetas y mermas quedan *fuera por ahora* (Entrega 1). El mismo compromiso aplaza ese cálculo a la E5. |

### 3.2 Simplificación para aprender (2026-11-04)

El equipo nunca había usado Java ni Spring Boot. Se decidió **priorizar el entendimiento y
la coherencia sobre la completitud**: el CU-01 quedó en su núcleo, con pocas pruebas que
sirven de ejemplo, y las plantillas pasaron a HTML plano. Lo que se quitó se retomará en
iteraciones siguientes, cuando el equipo domine el framework y TDD.

| Se mantiene (CU-01) | Se aplaza para iterar |
|---|---|
| HU-01: formulario de vendido y contado; guardar como BORRADOR | Restar lo **consumido en tandas** (depende de CU-03) |
| HU-01 criterio 2: no dos conciliaciones de la misma fecha; enlace a la existente | Existencia anterior = lo contado en la **última conciliación confirmada** (hoy se usa la existencia actual) |
| HU-01 criterio 3: `@Transactional`; Cancelar no guarda nada; no se concilian fechas futuras | Regla "solo fechas **posteriores** a la última confirmada" |
| HU-02 criterios 1 y 2: esperado = anterior − vendido; diferencia en rojo | HU-02 criterio 4: **alerta de reabastecimiento al confirmar** (mientras tanto está el panel de CU-02, `/inventario/alertas`) |
| HU-02 criterio 3: al confirmar, lo contado queda como existencia | **Descartar** un borrador |
| Compromiso E4 "consultar cierres previos": lista simple (fecha, total Z, estado) | Conteo de artículos con diferencia en el historial |

Pruebas: CU-01 tiene una prueba unitaria (fórmula y confirmar), tres de integración y una
web; además está la prueba de arranque. Las pruebas de CU-02 no se tocaron. El detalle está en
[conciliacion-cu01.md](conciliacion-cu01.md).

## 4. Cambios compartidos que afectan a todo el equipo

- **Tipos de artículo:** `INSUMO`, `PRODUCTO_REVENTA` y `PRODUCTO_ELABORADO`
  (constantes en `Articulo`). El antiguo `PRODUCTO_VENTA` ya no se usa. Detalle en la
  sección 5.1 de [conciliacion-cu01.md](conciliacion-cu01.md).
- **`ConciliacionDiaria.estado`** ahora es el enum `EstadoConciliacion`, no un `String`.
- **Recargar los datos semilla:** `data.sql` solo inserta en tablas vacías. Después de
  cambiarlo hay que detener la aplicación y **borrar la carpeta `./data/`**. En el
  siguiente arranque se crea de nuevo con los datos actualizados.
