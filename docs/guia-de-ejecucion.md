# Guía de ejecución

Guía detallada para ejecutar y probar Al-Tanto. El resumen está en el [README](../README.md#inicio-rápido).

Estos pasos sirven en Windows, Linux y macOS. No hace falta instalar Maven ni una base de
datos: el proyecto trae Maven Wrapper (`mvnw`), que descarga Maven solo, y usa H2, una
base de datos que se guarda en un archivo dentro del proyecto.

## Paso 0. Requisitos

| Requisito | Cómo verificarlo | Resultado esperado |
|---|---|---|
| **Git** | `git --version` | `git version 2.x` o superior |
| **JDK 21 o superior** (por ejemplo, [Eclipse Temurin 21](https://adoptium.net/)) | `java -version` | `version "21..."` o un número mayor |
| **Conexión a internet** | (solo la primera vez) | Maven y las dependencias se descargan en el primer arranque |
| **Puerto 8080 libre** | | Ver *Problemas frecuentes* si está ocupado |

> Si `java -version` responde, pero el paso 2 dice que no encuentra Java, configure la
> variable de entorno `JAVA_HOME` con la carpeta de instalación del JDK.

## Paso 1. Clonar el repositorio y entrar a la carpeta

```bash
git clone https://github.com/jugomezcr/unal-is1-altanto.git
cd unal-is1-altanto
```

## Paso 2. Arrancar la aplicación

Use el comando de su sistema operativo:

| Sistema | Comando |
|---|---|
| Linux / macOS / Git Bash | `./mvnw spring-boot:run` |
| Windows (PowerShell) | `.\mvnw.cmd spring-boot:run` |
| Windows (Símbolo del sistema, `cmd`) | `mvnw.cmd spring-boot:run` |

La primera vez tarda unos minutos, mientras descarga Maven y las dependencias. La
aplicación está lista cuando la terminal muestra una línea como esta:

```
Started AltantoApplication in 4.1 seconds
```

**Deje esa terminal abierta**: mientras siga abierta, la aplicación sigue funcionando.
En el primer arranque se crea la carpeta `data/` con la base de datos y sus datos de
ejemplo (insumos, productos, proveedores y una conciliación ya confirmada del 01/11/2026).

## Paso 3. Abrir la aplicación

Abra en el navegador: **<http://localhost:8080>**

Aparece la página de inicio de Al-Tanto, con los módulos disponibles de los sprints implementados.

## Paso 4. Probar el CU-01 Conciliar el día (CU-01-HU-01 y CU-01-HU-02)

1. En el menú, entre a **Conciliación (CU-01)**. También puede abrir <http://localhost:8080/conciliacion>.
2. Deje la fecha de hoy y escriba un **total de ventas del reporte Z**, por ejemplo `250000`.
3. En **Contado**, digite una cantidad para cada artículo. En **Vendido**, que solo
   aparece en los productos de reventa (kumis y gaseosa), digite lo vendido.
   Para ver una diferencia, cuente **14** de *Harina de Trigo Especial* (se esperaban 15).
4. Pulse **Guardar y ver diferencias**. Aparece la tabla *anterior − vendido = esperado*,
   comparada con lo contado. Las filas que no cuadran salen en rojo.
5. Pulse **Confirmar conciliación**. El estado pasa a **CONFIRMADA** y lo contado queda
   como existencia actual (la harina queda en 14 kg).
6. Extensión 1a: vuelva a **Conciliación (CU-01)** y cambie la fecha a **02/11/2026**
   (ya tiene un borrador) o a la fecha de hoy (ya quedó confirmada). Al guardar, el
   sistema no deja crear otra conciliación y ofrece **Ver la conciliación existente**.
7. Cierres previos: pulse **Ver cierres anteriores** (o abra
   <http://localhost:8080/conciliacion/historial>). Aparecen todas las conciliaciones, de
   la más reciente a la más antigua: la de hoy (CONFIRMADA), la del 02/11/2026 (BORRADOR) y
   la del 01/11/2026 (CONFIRMADA). Con **Ver diferencias** se abre la tabla de cualquiera.
8. Alertas (CU-02): en el menú, entre a **Alertas**. La harina aparece en alerta
   porque quedó por debajo de su umbral de 25 kg.

> El detalle del módulo de alertas está en [docs/hito-4/alertas-cu02.md](hito-4/alertas-cu02.md).

## Paso 4b. Probar el CU-03 Registrar una tanda (CU-03-HU-01 y CU-03-HU-02)

1. En el menú, entre a **Producción (CU-03)**. También puede abrir
   <http://localhost:8080/produccion/tandas>.
2. Elija el producto **Pan Francés Tradicional**, digite la **harina pesada** (por ejemplo
   `10`), las **unidades obtenidas** (por ejemplo `120`) y el **maestro panadero**.
3. En **Insumos gastados**, digite la cantidad de cada insumo. Para ver el descuento, gaste
   **10** de *Harina de Trigo Especial* (había 15 kg).
4. Pulse **Registrar tanda**. Aparece el resumen con la tanda y los insumos descontados; la
   harina queda en **5 kg**.
5. Existencia insuficiente: registre otra tanda gastando **20** de harina (solo hay 15). El
   sistema no registra la tanda y avisa que la harina no alcanza.

> El detalle del módulo está en [docs/hito-5/produccion-cu03.md](hito-5/produccion-cu03.md).

## Paso 4c. Probar el CU-04 Recibir pedido (CU-04-HU-01)

1. En el menú, entre a **Recepción**. También puede abrir
   <http://localhost:8080/recepcion-pedidos/pendientes>.
2. En la tabla de pedidos pendientes, pulse **Recibir pedido** en el pedido #1 (de *Harinera del Valle S.A.*).
3. Aparece el formulario con las líneas del pedido. Puede digitar las cantidades recibidas, usar el botón **Igualar a pedido** o ingresar cero (`0`).
4. Pulse **Confirmar recepción**. El pedido queda cerrado con la fecha actual y las existencias en inventario suben con lo recibido.
5. Doble recepción: si intenta ingresar de nuevo a <http://localhost:8080/recepcion-pedidos/1>, el sistema rechaza la operación informando que el pedido ya fue recibido.

> El detalle del módulo está en [docs/hito-5/recepcion-pedidos-cu04.md](hito-5/recepcion-pedidos-cu04.md).

## Paso 4d. Probar la compra de emergencia (CU-04-HU-02)

1. En el menú, entre a **Compra de emergencia**. También puede abrir
   <http://localhost:8080/recepcion-pedidos/emergencia>.
2. Elija **Harina de Trigo Especial**, cantidad recibida `40`, precio pagado `4000` y precio
   habitual del mayorista `3200` (precios por kilogramo).
3. Pulse **Ver sobrecosto**. Aparece la diferencia: **32000.00** pesos y **25.00 %**. Todavía
   no se guardó nada: **Cancelar** descarta la compra.
4. Pulse **Confirmar compra**. El resumen muestra el sobrecosto y la existencia de la harina
   sube en 40 kg (siguiendo los pasos anteriores, pasa de 4 a **44 kg**).
5. Entre a **Alertas**: la harina ya no aparece en alerta, porque supera su umbral de 25 kg.

> Detalle en [docs/hito-5/compra-emergencia-cu04-hu02.md](hito-5/compra-emergencia-cu04-hu02.md).

## Paso 5 (opcional). Ver la base de datos

1. Abra <http://localhost:8080/h2-console>.
2. Llene el formulario así y pulse **Connect**:
   - **JDBC URL:** `jdbc:h2:file:./data/altanto`
   - **User Name:** `sa`
   - **Password:** (vacía)
3. Ejemplo de consulta: `SELECT * FROM CONCILIACIONES_DIARIAS;`

## Paso 6. Detener la aplicación

En la terminal del paso 2, pulse **Ctrl + C**. Si pregunta "¿Desea terminar el trabajo
por lotes (S/N)?", responda `S`.

## Paso 7. Correr las pruebas automáticas

Con la aplicación detenida:

| Sistema | Comando |
|---|---|
| Linux / macOS / Git Bash | `./mvnw test` |
| Windows (PowerShell) | `.\mvnw.cmd test` |
| Windows (`cmd`) | `mvnw.cmd test` |

Debe terminar con `Failures: 0, Errors: 0` y `BUILD SUCCESS`. Las pruebas
usan una base de datos en memoria propia, así que no modifican la carpeta `data/`.

## Problemas frecuentes

| Síntoma | Solución |
|---|---|
| `Permission denied` al ejecutar `./mvnw` (Linux/macOS) | `chmod +x mvnw` y repetir el paso 2 |
| `JAVA_HOME not found` o `JAVA_HOME is set to an invalid directory` | Instalar el JDK 21+ y apuntar `JAVA_HOME` a su carpeta |
| `Port 8080 was already in use` | Cerrar el programa que usa ese puerto, o arrancar en otro puerto: `./mvnw spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"` y abrir <http://localhost:8081> |
| Quiero volver a los datos de ejemplo | Detener la aplicación (paso 6), borrar la carpeta `data/` y repetir el paso 2 |

