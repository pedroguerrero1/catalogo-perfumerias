-- V1: esquema inicial del catálogo (Etapa 4).
-- Fuente: docs/modelo-datos.md, sección "SQL inicial". Convenciones en D-015.
-- Las tablas se crean en orden de dependencia: cada FK apunta a una tabla ya creada.
-- Los datos de ejemplo van en la V2 (D-010); pedidos y pagos, en la Etapa 12.

CREATE TABLE perfumerias (
    id                       BIGINT        NOT NULL AUTO_INCREMENT,
    slug                     VARCHAR(60)   NOT NULL,
    nombre                   VARCHAR(100)  NOT NULL,
    descripcion              VARCHAR(1000) NULL,
    logo_url                 VARCHAR(500)  NULL,
    logo_id                  VARCHAR(255)  NULL,
    color_principal          CHAR(7)       NULL,
    whatsapp                 VARCHAR(20)   NULL,
    instagram                VARCHAR(50)   NULL,
    direccion                VARCHAR(255)  NULL,
    email_contacto           VARCHAR(150)  NULL,
    comportamiento_sin_stock VARCHAR(20)   NOT NULL DEFAULT 'DESHABILITAR_BOTON',
    seo_titulo               VARCHAR(70)   NULL,
    seo_descripcion          VARCHAR(160)  NULL,
    activa                   BOOLEAN       NOT NULL DEFAULT TRUE,
    creado_en                DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_perfumerias PRIMARY KEY (id),
    CONSTRAINT uk_perfumerias_slug UNIQUE (slug),
    CONSTRAINT ck_perfumerias_sin_stock CHECK (comportamiento_sin_stock IN ('DESHABILITAR_BOTON', 'MOSTRAR_BOTON'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE usuarios (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    perfumeria_id  BIGINT       NOT NULL,
    email          VARCHAR(150) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    nombre         VARCHAR(100) NOT NULL,
    rol            VARCHAR(20)  NOT NULL DEFAULT 'ADMIN',
    activo         BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT fk_usuarios_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT,
    CONSTRAINT ck_usuarios_rol CHECK (rol IN ('ADMIN'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE marcas (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    perfumeria_id  BIGINT      NOT NULL,
    nombre         VARCHAR(80) NOT NULL,
    creado_en      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_marcas PRIMARY KEY (id),
    CONSTRAINT uk_marcas_perfumeria_nombre UNIQUE (perfumeria_id, nombre),
    CONSTRAINT fk_marcas_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE categorias (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    perfumeria_id  BIGINT       NOT NULL,
    nombre         VARCHAR(80)  NOT NULL,
    slug           VARCHAR(90)  NOT NULL,
    descripcion    VARCHAR(500) NULL,
    creado_en      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_categorias PRIMARY KEY (id),
    CONSTRAINT uk_categorias_perfumeria_nombre UNIQUE (perfumeria_id, nombre),
    CONSTRAINT uk_categorias_perfumeria_slug UNIQUE (perfumeria_id, slug),
    CONSTRAINT fk_categorias_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE tipos_producto (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    perfumeria_id  BIGINT      NOT NULL,
    nombre         VARCHAR(50) NOT NULL,
    creado_en      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_tipos_producto PRIMARY KEY (id),
    CONSTRAINT uk_tipos_producto_perfumeria_nombre UNIQUE (perfumeria_id, nombre),
    CONSTRAINT fk_tipos_producto_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE productos (
    id               BIGINT            NOT NULL AUTO_INCREMENT,
    perfumeria_id    BIGINT            NOT NULL,
    marca_id         BIGINT            NOT NULL,
    categoria_id     BIGINT            NOT NULL,
    tipo_producto_id BIGINT            NOT NULL,
    nombre           VARCHAR(150)      NOT NULL,
    slug             VARCHAR(180)      NOT NULL,
    genero           VARCHAR(10)       NOT NULL,
    mililitros       SMALLINT UNSIGNED NOT NULL,
    precio           DECIMAL(12, 2)    NOT NULL,
    descripcion      VARCHAR(2000)     NULL,
    notas_salida     VARCHAR(255)      NULL,
    notas_corazon    VARCHAR(255)      NULL,
    notas_fondo      VARCHAR(255)      NULL,
    imagen_url       VARCHAR(500)      NULL,
    imagen_id        VARCHAR(255)      NULL,
    stock            INT UNSIGNED      NOT NULL DEFAULT 0,
    activo           BOOLEAN           NOT NULL DEFAULT TRUE,
    creado_en        DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en   DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_productos PRIMARY KEY (id),
    CONSTRAINT uk_productos_perfumeria_slug UNIQUE (perfumeria_id, slug),
    CONSTRAINT fk_productos_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT,
    CONSTRAINT fk_productos_marca FOREIGN KEY (marca_id) REFERENCES marcas (id) ON DELETE RESTRICT,
    CONSTRAINT fk_productos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id) ON DELETE RESTRICT,
    CONSTRAINT fk_productos_tipo_producto FOREIGN KEY (tipo_producto_id) REFERENCES tipos_producto (id) ON DELETE RESTRICT,
    CONSTRAINT ck_productos_genero CHECK (genero IN ('HOMBRE', 'MUJER', 'UNISEX')),
    CONSTRAINT ck_productos_mililitros CHECK (mililitros > 0),
    CONSTRAINT ck_productos_precio CHECK (precio >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX idx_productos_listado ON productos (perfumeria_id, activo, categoria_id);
