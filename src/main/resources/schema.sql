-- =============================================================================
-- ESQUEMA RELACIONAL H2 — SISTEMA AL-TANTO (PANADERÍA DE LEONARDO BETANCUR)
-- Ingeniería de Software I · Equipo Hefesto · Grupo 4
-- =============================================================================
-- Cuándo corre: Spring lo ejecuta al arrancar (spring.sql.init.mode=always), ANTES de
-- data.sql. "IF NOT EXISTS" hace que no falle ni borre nada si las tablas ya existen.
-- Relación con Java: cada tabla con clase @Entity está en persistencia/entidad/.
-- Hibernate NO crea tablas (ddl-auto=validate): solo revisa que coincidan con las
-- entidades: si una entidad pide una columna que no existe aquí, la app no arranca.
-- =============================================================================

-- Secuencias para generación de identificadores.
-- Las usa @GeneratedValue(SEQUENCE) en cada entidad. Empiezan en 100 para que los ids
-- no choquen con los ids fijos (1, 2, 3...) de los datos de ejemplo de data.sql.
CREATE SEQUENCE IF NOT EXISTS proveedor_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS articulo_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS conciliacion_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS detalle_conciliacion_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS alerta_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS tanda_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS detalle_tanda_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS pedido_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS detalle_pedido_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS compra_emergencia_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS factura_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS pago_seq START WITH 100;
CREATE SEQUENCE IF NOT EXISTS cierre_seq START WITH 100;

-- 1. TABLA: PROVEEDORES
-- Entidad: Proveedor
CREATE TABLE IF NOT EXISTS proveedores (
    id BIGINT PRIMARY KEY,
    nit VARCHAR(20) NOT NULL UNIQUE,
    razon_social VARCHAR(150) NOT NULL,
    nombre_contacto VARCHAR(100),
    telefono VARCHAR(30) NOT NULL,
    categoria_suministro VARCHAR(50) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- 2. TABLA: ARTICULOS (Base de Insumos y Productos Terminados)
-- Entidad: Articulo. tipo_articulo = INSUMO | PRODUCTO_REVENTA | PRODUCTO_ELABORADO
CREATE TABLE IF NOT EXISTS articulos (
    id BIGINT PRIMARY KEY,
    codigo VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(120) NOT NULL,
    descripcion VARCHAR(255),
    tipo_articulo VARCHAR(30) NOT NULL,
    unidad_medida VARCHAR(20) NOT NULL,
    existencia_actual NUMERIC(12, 3) NOT NULL DEFAULT 0.000,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

-- 3. TABLA: INSUMOS_CONFIG (Parámetros de Reabastecimiento y Recetas)
-- Entidad: InsumoConfig. Relación 1 a 1 con articulos (misma llave primaria).
CREATE TABLE IF NOT EXISTS insumos_config (
    articulo_id BIGINT PRIMARY KEY,
    proveedor_habitual_id BIGINT,
    umbral_minimo NUMERIC(12, 3) NOT NULL,
    consumo_promedio_diario NUMERIC(12, 3) NOT NULL DEFAULT 0.000,
    presentacion_compra VARCHAR(30) NOT NULL,
    factor_conversion_presentacion NUMERIC(12, 3) NOT NULL,
    CONSTRAINT fk_ins_articulo FOREIGN KEY (articulo_id) 
        REFERENCES articulos (id) ON DELETE CASCADE,
    CONSTRAINT fk_ins_proveedor FOREIGN KEY (proveedor_habitual_id) 
        REFERENCES proveedores (id)
);

-- 4. TABLA: PRODUCTOS_VENTA_CONFIG (Configuración para Mostrador y Reporte Z)
-- Todavía sin entidad: se usará cuando se integre el reporte Z por producto.
CREATE TABLE IF NOT EXISTS productos_venta_config (
    articulo_id BIGINT PRIMARY KEY,
    codigo_plu INTEGER NOT NULL UNIQUE,
    precio_venta_unitario NUMERIC(10, 2) NOT NULL,
    CONSTRAINT fk_pvc_articulo FOREIGN KEY (articulo_id) 
        REFERENCES articulos (id) ON DELETE CASCADE
);

-- 5. TABLA: CONCILIACIONES_DIARIAS (Cierres de Caja y Turnos Diarios)
-- Entidad: ConciliacionDiaria (CU-01). UNIQUE en la fecha: una conciliación por día.
CREATE TABLE IF NOT EXISTS conciliaciones_diarias (
    id BIGINT PRIMARY KEY,
    fecha_conciliacion DATE NOT NULL UNIQUE,
    total_venta_reporte_z NUMERIC(12, 2) NOT NULL,
    fecha_hora_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR',
    observaciones VARCHAR(500)
);

-- 6. TABLA: DETALLES_CONCILIACION (Líneas de Balance Físico vs Teórico)
-- Entidad: DetalleConciliacion (CU-01). Una línea por artículo conciliado.
CREATE TABLE IF NOT EXISTS detalles_conciliacion (
    id BIGINT PRIMARY KEY,
    conciliacion_id BIGINT NOT NULL,
    articulo_id BIGINT NOT NULL,
    existencia_anterior NUMERIC(12, 3) NOT NULL,
    cantidad_recibida NUMERIC(12, 3) NOT NULL DEFAULT 0.000,
    cantidad_salida NUMERIC(12, 3) NOT NULL DEFAULT 0.000,
    existencia_esperada NUMERIC(12, 3) NOT NULL,
    cantidad_contada NUMERIC(12, 3) NOT NULL,
    diferencia NUMERIC(12, 3) NOT NULL,
    CONSTRAINT fk_det_conciliacion FOREIGN KEY (conciliacion_id) 
        REFERENCES conciliaciones_diarias (id) ON DELETE CASCADE,
    CONSTRAINT fk_det_articulo FOREIGN KEY (articulo_id) 
        REFERENCES articulos (id)
);

-- 7. TABLA: ALERTAS_REABASTECIMIENTO (Monitoreo de Quiebre de Stock)
-- Todavía sin entidad: hoy las alertas se calculan al vuelo (CU-02); no se guardan.
CREATE TABLE IF NOT EXISTS alertas_reabastecimiento (
    id BIGINT PRIMARY KEY,
    insumo_id BIGINT NOT NULL,
    fecha_generacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    existencia_alerta NUMERIC(12, 3) NOT NULL,
    umbral_alerta NUMERIC(12, 3) NOT NULL,
    deficit_calculado NUMERIC(12, 3) NOT NULL,
    atendida BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_ale_insumo FOREIGN KEY (insumo_id) 
        REFERENCES articulos (id)
);

-- 8. TABLA: TANDAS_PRODUCCION (Registro de Horneadas del Maestro Panadero)
-- Entidad: TandaProduccion (CU-03).
CREATE TABLE IF NOT EXISTS tandas_produccion (
    id BIGINT PRIMARY KEY,
    fecha DATE NOT NULL,
    articulo_producto_id BIGINT NOT NULL,
    harina_base_kg NUMERIC(10, 2) NOT NULL,
    unidades_obtenidas INTEGER NOT NULL,
    maestro_panadero VARCHAR(100) NOT NULL,
    observaciones VARCHAR(255),
    CONSTRAINT fk_tanda_producto FOREIGN KEY (articulo_producto_id) 
        REFERENCES articulos (id)
);

-- 9. TABLA: DETALLES_TANDA_INSUMO (Insumos Consumidos por Tanda)
-- Entidad: DetalleTandaInsumo (CU-03). ON DELETE CASCADE: borrar la tanda borra sus líneas.
CREATE TABLE IF NOT EXISTS detalles_tanda_insumo (
    id BIGINT PRIMARY KEY,
    tanda_id BIGINT NOT NULL,
    insumo_id BIGINT NOT NULL,
    cantidad_consumida NUMERIC(10, 3) NOT NULL,
    CONSTRAINT fk_dti_tanda FOREIGN KEY (tanda_id) 
        REFERENCES tandas_produccion (id) ON DELETE CASCADE,
    CONSTRAINT fk_dti_insumo FOREIGN KEY (insumo_id)
        REFERENCES articulos (id)
);

-- 10. TABLAS: PEDIDOS Y DETALLES DE PEDIDO (CU-04-HU-01)
-- Las líneas repetidas para un artículo se conservan de forma independiente.
CREATE TABLE IF NOT EXISTS pedidos (
    id BIGINT PRIMARY KEY,
    proveedor_id BIGINT NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    fecha_pedido DATE NOT NULL,
    fecha_recepcion DATE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_pedido_fecha_cierre CHECK (estado <> 'CERRADO' OR fecha_recepcion IS NOT NULL),
    CONSTRAINT fk_pedido_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES proveedores (id)
);

CREATE TABLE IF NOT EXISTS detalles_pedido (
    id BIGINT PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    articulo_id BIGINT NOT NULL,
    cantidad_pedida NUMERIC(12, 3) NOT NULL,
    cantidad_recibida NUMERIC(12, 3),
    CONSTRAINT ck_det_pedido_cant_pedida CHECK (cantidad_pedida >= 0),
    CONSTRAINT ck_det_pedido_cant_recibida CHECK (cantidad_recibida IS NULL OR cantidad_recibida >= 0),
    CONSTRAINT fk_det_pedido_pedido FOREIGN KEY (pedido_id)
        REFERENCES pedidos (id) ON DELETE CASCADE,
    CONSTRAINT fk_det_pedido_articulo FOREIGN KEY (articulo_id)
        REFERENCES articulos (id)
);

-- 11. TABLA: COMPRAS_EMERGENCIA (CU-04-HU-02)
-- Entidad: CompraEmergencia. Una compra = un artículo. Los precios son POR UNIDAD de
-- inventario. El sobrecosto (en pesos y en %) se guarda calculado: es lo que marca la compra.
CREATE TABLE IF NOT EXISTS compras_emergencia (
    id BIGINT PRIMARY KEY,
    fecha DATE NOT NULL,
    articulo_id BIGINT NOT NULL,
    cantidad_recibida NUMERIC(12, 3) NOT NULL,
    precio_pagado NUMERIC(12, 2) NOT NULL,
    precio_habitual NUMERIC(12, 2) NOT NULL,
    sobrecosto_pesos NUMERIC(18, 2) NOT NULL,
    sobrecosto_porcentaje NUMERIC(16, 2) NOT NULL,
    CONSTRAINT ck_compra_em_cantidad CHECK (cantidad_recibida > 0),
    CONSTRAINT ck_compra_em_precios CHECK (precio_pagado > 0 AND precio_habitual > 0),
    CONSTRAINT fk_compra_em_articulo FOREIGN KEY (articulo_id)
        REFERENCES articulos (id)
);

-- 12. TABLA: FACTURAS (CU-05-HU-01)
-- Entidad: Factura. Una factura de un proveedor, con su número, fecha y valor total.
-- Las reglas del número y del valor se validan en el servicio, no en la tabla.
CREATE TABLE IF NOT EXISTS facturas (
    id BIGINT PRIMARY KEY,
    proveedor_id BIGINT NOT NULL,
    numero VARCHAR(40) NOT NULL,
    fecha DATE NOT NULL,
    valor NUMERIC(12, 2) NOT NULL,
    CONSTRAINT fk_factura_proveedor FOREIGN KEY (proveedor_id)
        REFERENCES proveedores (id)
);

-- 13. TABLA: PAGOS (CU-05-HU-02)
-- Entidad: Pago. Un pago sobre una factura; una factura puede tener varios.
-- Las reglas del valor, la fecha y el saldo se validan en el servicio, no en la tabla.
CREATE TABLE IF NOT EXISTS pagos (
    id BIGINT PRIMARY KEY,
    factura_id BIGINT NOT NULL,
    fecha DATE NOT NULL,
    valor NUMERIC(12, 2) NOT NULL,
    CONSTRAINT fk_pago_factura FOREIGN KEY (factura_id)
        REFERENCES facturas (id)
);

-- 14. TABLA: CIERRES_MENSUALES (CU-06-HU-02)
-- Entidad: CierreMensual. Un cierre por mes (UNIQUE en anio, mes).
-- resultado = total_ventas - total_pagos (puede ser negativo si los pagos superan las ventas).
CREATE TABLE IF NOT EXISTS cierres_mensuales (
    id BIGINT PRIMARY KEY,
    anio INTEGER NOT NULL,
    mes INTEGER NOT NULL,
    total_ventas NUMERIC(14, 2) NOT NULL,
    total_pagos NUMERIC(14, 2) NOT NULL,
    resultado NUMERIC(14, 2) NOT NULL,
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_cierre_mes CHECK (mes BETWEEN 1 AND 12),
    CONSTRAINT uq_cierre_anio_mes UNIQUE (anio, mes)
);
