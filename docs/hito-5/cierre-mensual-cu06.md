# CU-06: Calcular el cierre del mes (CU-06-HU-01 y CU-06-HU-02)

## 1. Flujo en la aplicación

```text
GET  /cierre           → formulario para elegir año y mes terminado
POST /cierre/calcular  → suma ventas y pagos, lista días sin conciliar y muestra el resumen
POST /cierre/confirmar → guarda el cierre si el mes no estaba cerrado y redirige al historial
GET  /cierre/historial → lista los cierres guardados del más reciente al más antiguo
```

El cálculo toma un mes ya terminado (año entre 1900 y 2100, mes entre 1 y 12, anterior al mes en curso) y suma las ventas diarias del reporte Z únicamente de las conciliaciones en estado `CONFIRMADA` (los borradores no suman). Luego suma todos los pagos a proveedores registrados en ese mes y calcula la diferencia (`totalVentas - totalPagos`), que puede ser negativa si los egresos superaron las ventas.

Antes de guardar, la pantalla de resumen muestra los totales y, si existen días del mes sin conciliación confirmada, los lista como aviso para que el Administrador decida si continúa o cancela. Cancelar vuelve al formulario sin modificar la base de datos. Un mes sin ventas ni pagos también puede calcularse y cerrarse (con totales en cero).

Al confirmar, el cierre queda guardado de forma permanente e inmutable y el Administrador es redirigido al historial, donde los meses se presentan legibles en español (`año-mes`, por ejemplo `2026-noviembre`), ordenados del más reciente al más antiguo. Cada mes se cierra una sola vez: si se intenta confirmar un mes ya cerrado, el servicio lanza `CierreDuplicadoException` y la vista regresa al formulario con el error.

## 2. Archivos principales

| Capa | Archivos | Responsabilidad |
|---|---|---|
| presentacion | `FormatoMes` | Opciones de los 12 meses en español y formato `año-mes`. |
| presentacion/controlador | `CierreMensualController` | Rutas del formulario, cálculo, confirmación e historial. |
| presentacion/formulario | `MesForm` | Validación de rango para año y mes y conversión a `YearMonth`. |
| negocio/servicio | `CierreMensualService` | Cálculo del resumen, validación de unicidad y guardado transaccional. |
| negocio/calculo | `CalculadoraDiasFaltantes` | Cálculo puro de los días del mes sin conciliación confirmada. |
| negocio/dto | `ResumenCierre` | Transporte de totales, resultado calculado y días faltantes. |
| negocio/excepcion | `CierreDuplicadoException` | Error de negocio al intentar cerrar un mes ya registrado. |
| persistencia/entidad | `CierreMensual` | Entidad inmutable mapeada a `cierres_mensuales`. |
| persistencia/repositorio | `CierreMensualRepository`, `ConciliacionRepository`, `PagoRepository` | Persistencia de cierres y consultas de agregación por rango de fechas. |
| templates | `cierre/formulario.html`, `cierre/resumen.html`, `cierre/historial.html` | Selección de mes, resumen con avisos e historial de cierres. |

## 3. Pruebas

```bash
./mvnw test
```

Las pruebas del caso de uso cubren cálculo puro, repositorios, servicio, formularios y capa web:

- `CalculadoraDiasFaltantesTest`: detección ordenada de días faltantes en meses con y sin bisiesto.
- `CierreMensualRepositoryTest`: secuencia `cierre_seq`, resultados negativos, orden descendente y unicidad por año y mes.
- `ConciliacionRepositoryTest`: suma de ventas solo de conciliaciones `CONFIRMADA` y listado de fechas en el rango inclusivo.
- `PagoRepositoryTest`: suma de pagos por rango de fechas y retorno en cero sin registros.
- `CierreMensualServiceTest`: exclusión de borradores, resultado negativo sin persistencia previa al confirmar, mes sin datos y rechazo de cierre duplicado.
- `FormatoMesTest` y `MesFormTest`: formato en español, validaciones de año y mes y conversión a `YearMonth`.
- `CierreMensualControllerTest`: formulario, cálculo, aviso de días faltantes, cancelación sin guardar, rechazo de meses en curso o futuros, confirmación con flash message, rechazo de mes ya cerrado e historial ordenado.

## 4. Decisiones de persistencia

`CierreMensual` no expone setters: una vez confirmado el cierre de un mes, sus cifras quedan congeladas como instantánea contable junto con `fecha_registro`.

La tabla `cierres_mensuales` usa la secuencia `cierre_seq` para la llave primaria, `NUMERIC(14, 2)` para `total_ventas`, `total_pagos` y `resultado`, la restricción `ck_cierre_mes` (`1..12`) y la restricción única `uq_cierre_anio_mes (anio, mes)` para respaldar en base de datos la regla de un único cierre por mes. En `data.sql` se incluye el cierre de `2026-octubre` como dato inicial de historial.
