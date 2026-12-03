-- Esquema de la base de datos de Miscelánea Sandy (coincide con el diccionario de datos)

CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario      BIGINT       NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(100) NOT NULL,
    usuario         VARCHAR(50)  NOT NULL,
    contrasena_hash VARCHAR(255) NOT NULL,
    rol             VARCHAR(20)  NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id_usuario),
    UNIQUE KEY uk_usuarios_usuario (usuario)
);

CREATE TABLE IF NOT EXISTS categorias (
    id_categoria BIGINT       NOT NULL AUTO_INCREMENT,
    nombre       VARCHAR(60)  NOT NULL,
    descripcion  VARCHAR(150) NULL,
    PRIMARY KEY (id_categoria)
);

CREATE TABLE IF NOT EXISTS proveedores (
    id_proveedor BIGINT       NOT NULL AUTO_INCREMENT,
    nombre       VARCHAR(100) NOT NULL,
    telefono     VARCHAR(15)  NULL,
    direccion    VARCHAR(150) NULL,
    PRIMARY KEY (id_proveedor)
);

CREATE TABLE IF NOT EXISTS productos (
    id_producto   BIGINT        NOT NULL AUTO_INCREMENT,
    nombre        VARCHAR(120)  NOT NULL,
    descripcion   VARCHAR(200)  NULL,
    id_categoria  BIGINT        NOT NULL,
    id_proveedor  BIGINT        NULL,
    precio_compra DECIMAL(10,2) NOT NULL,
    precio_venta  DECIMAL(10,2) NOT NULL,
    stock_actual  INT           NOT NULL DEFAULT 0,
    stock_minimo  INT           NOT NULL DEFAULT 5,
    unidad_medida VARCHAR(20)   NOT NULL DEFAULT 'pieza',
    activo        BOOLEAN       NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id_producto),
    CONSTRAINT fk_productos_categoria FOREIGN KEY (id_categoria) REFERENCES categorias (id_categoria),
    CONSTRAINT fk_productos_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedores (id_proveedor)
);

CREATE TABLE IF NOT EXISTS ventas (
    id_venta    BIGINT        NOT NULL AUTO_INCREMENT,
    folio       VARCHAR(20)   NOT NULL,
    fecha_hora  DATETIME      NOT NULL,
    id_usuario  BIGINT        NOT NULL,
    total       DECIMAL(10,2) NOT NULL,
    metodo_pago VARCHAR(20)   NOT NULL,
    PRIMARY KEY (id_venta),
    UNIQUE KEY uk_ventas_folio (folio),
    CONSTRAINT fk_ventas_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios (id_usuario)
);

CREATE TABLE IF NOT EXISTS detalle_venta (
    id_detalle      BIGINT        NOT NULL AUTO_INCREMENT,
    id_venta        BIGINT        NOT NULL,
    id_producto     BIGINT        NOT NULL,
    cantidad        INT           NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    subtotal        DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (id_detalle),
    CONSTRAINT fk_detalle_venta   FOREIGN KEY (id_venta)    REFERENCES ventas (id_venta),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (id_producto) REFERENCES productos (id_producto)
);

CREATE TABLE IF NOT EXISTS entradas_mercancia (
    id_entrada     BIGINT        NOT NULL AUTO_INCREMENT,
    id_producto    BIGINT        NOT NULL,
    id_proveedor   BIGINT        NULL,
    id_usuario     BIGINT        NOT NULL,
    cantidad       INT           NOT NULL,
    costo_unitario DECIMAL(10,2) NOT NULL,
    fecha_hora     DATETIME      NOT NULL,
    PRIMARY KEY (id_entrada),
    CONSTRAINT fk_entradas_producto  FOREIGN KEY (id_producto)  REFERENCES productos (id_producto),
    CONSTRAINT fk_entradas_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedores (id_proveedor),
    CONSTRAINT fk_entradas_usuario   FOREIGN KEY (id_usuario)   REFERENCES usuarios (id_usuario)
);
