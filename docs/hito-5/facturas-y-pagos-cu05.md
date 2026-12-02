# CU-05: Registrar facturas y pagos a proveedores (CU-05-HU-01 y CU-05-HU-02)

## 1. Flujo en la aplicación

```text
GET  /facturas/nueva                 → formulario de registro de factura
POST /facturas                       → valida y registra la factura; permite un pago inicial opcional
GET  /facturas/{id}                  → resumen de la factura, sus pagos y saldo pendiente
GET  /facturas/{id}/pagos/nuevo      → formulario para registrar un pago
POST /facturas/{id}/pagos            → valida y registra el pago
GET  /facturas                       → selector de proveedor e historial de facturas y pagos
```

La factura se registra seleccionando un proveedor activo e ingresando su número, fecha y valor. El número admite máximo 40 caracteres y no puede repetirse para un mismo proveedor. El valor debe ser mayor que cero y admite máximo 10 enteros y 2 decimales. No se permiten fechas futuras.

Al registrar una factura se puede incluir un pago inicial opcional. Para hacerlo deben proporcionarse tanto la fecha como el valor del pago; si el registro del pago falla, la transacción revierte también la factura.

Una factura puede recibir múltiples pagos. Cada pago debe ser mayor que cero, respetar el límite de 10 enteros y 2 decimales y no superar el saldo pendiente. Se permiten pagos con fecha anterior a la fecha de la factura, pero no fechas futuras.

El saldo pendiente se calcula restando del valor de la factura la suma de sus pagos; no se almacena como un valor independiente. Los pagos se muestran del más antiguo al más reciente y las facturas del proveedor de la más reciente a la más antigua. Cuando el saldo llega a cero, la aplicación deja de ofrecer la opción de registrar otro pago.

La consulta del historial permite seleccionar un proveedor y visualizar sus facturas, pagos, total pagado y saldo pendiente. Cancelar desde los formularios es un enlace de navegación y no registra cambios.

## 2. Archivos principales

| Capa | Archivos | Responsabilidad |
|---|---|---|
| presentacion/controlador | `FacturaController`, `PagoController`, `HistorialFacturasController` | Rutas, formularios y consulta del historial. |
| presentacion/formulario | `FacturaForm`, `PagoForm` | Datos y validaciones de los formularios. |
| negocio/servicio | `FacturaService` | Validación y registro transaccional de facturas y pago inicial. |
| negocio/servicio | `PagoService` | Validación, registro de pagos y cálculo del saldo pendiente. |
| negocio/servicio | `HistorialFacturasService` | Consulta y agrupación de facturas con sus pagos. |
| negocio/dto | `DatosPago`, `FacturaConPagos` | Datos de pago y representación de facturas con sus pagos. |
| persistencia/entidad | `Factura`, `Pago` | Entidades de persistencia. |
| persistencia/repositorio | `FacturaRepository`, `PagoRepository` | Acceso a facturas y pagos. |
| templates | `facturas/nueva.html`, `facturas/pago-nuevo.html`, `facturas/resumen.html`, `facturas/historial.html` | Formularios, resumen e historial. |

## 3. Pruebas

```bash
./mvnw test
```

Las pruebas se distribuyen entre servicios, persistencia, formularios y controladores:

- `FacturaServiceTest`: registro de facturas, número repetido por proveedor, validaciones de fecha y valor, y proveedores fuera del catálogo.
- `PagoServiceTest`: pagos parciales, anticipos, rechazo de excesos, validaciones y orden de los pagos.
- `PagoInicialTransaccionTest`: atomicidad del registro de factura y pago inicial; si el pago falla, no se conserva la factura.
- `FacturaPersistenciaTest` y `PagoPersistenciaTest`: persistencia y concurrencia. Verifican que no se duplique una factura ni se supere el saldo con operaciones simultáneas.
- `HistorialFacturasServiceTest` y `PagoRepositoryTest`: consulta de facturas y pagos por proveedor y ordenamiento.
- `FacturaControllerTest`, `PagoControllerTest`, `PagoInicialControllerTest` e `HistorialFacturasControllerTest`: formularios, registro, errores, cancelación, resumen e historial.
- `FacturaFormTest`: validación del pago inicial, que exige fecha y valor juntos o ambos vacíos.

## 4. Decisiones de persistencia

`Factura` y `Pago` son registros que se crean una vez y no tienen setters para modificar sus datos.

La relación es de muchos a uno: un proveedor puede tener varias facturas y una factura puede tener varios pagos. Cada factura referencia obligatoriamente a un proveedor y cada pago a una factura (`nullable = false`).

Los valores monetarios se representan mediante `BigDecimal`, con precisión 12 y escala 2. El saldo pendiente no se almacena en una columna: se calcula restando al valor de la factura la suma de sus pagos.
