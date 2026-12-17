-- V3: carrito, pedidos y pagos con Mercado Pago (D-016 a D-018).
-- No hay tabla de carrito: vive en el navegador y el backend recalcula todo al crear el pedido (D-016).
-- Las cuatro tablas van juntas porque el modelo es uno solo (docs/modelo-datos.md), aunque
-- credenciales_mercadopago y pagos recién se usan en la Etapa 13.

-- Una fila por perfumería que cobra online (D-018). Token y secreto cifrados con AES-GCM: nunca en texto plano.
CREATE TABLE credenciales_mercadopago (
    id                     BIGINT       NOT NULL AUTO_INCREMENT,
    perfumeria_id          BIGINT       NOT NULL,
    access_token_cifrado   VARCHAR(512) NOT NULL,
    webhook_secret_cifrado VARCHAR(512) NOT NULL,
    modo                   VARCHAR(10)  NOT NULL,
    activo                 BOOLEAN      NOT NULL DEFAULT FALSE,
    creado_en              DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_credenciales_mercadopago PRIMARY KEY (id),
    CONSTRAINT uk_credenciales_mercadopago_perfumeria UNIQUE (perfumeria_id),
    CONSTRAINT fk_credenciales_mercadopago_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT,
    CONSTRAINT ck_credenciales_mercadopago_modo CHECK (modo IN ('PRUEBA', 'PRODUCCION'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- El código es aleatorio y no secuencial: se puede compartir en la URL del pedido sin dejar adivinar otros.
-- El total es solo de productos: el envío se coordina por WhatsApp (D-016).
CREATE TABLE pedidos (
    id                 BIGINT         NOT NULL AUTO_INCREMENT,
    perfumeria_id      BIGINT         NOT NULL,
    codigo             CHAR(10)       NOT NULL,
    estado             VARCHAR(20)    NOT NULL DEFAULT 'PENDIENTE_PAGO',
    comprador_nombre   VARCHAR(100)   NOT NULL,
    comprador_email    VARCHAR(150)   NOT NULL,
    comprador_telefono VARCHAR(20)    NOT NULL,
    tipo_entrega       VARCHAR(10)    NOT NULL,
    direccion_entrega  VARCHAR(255)   NULL,
    total              DECIMAL(12, 2) NOT NULL,
    mp_preferencia_id  VARCHAR(100)   NULL,
    vence_en           DATETIME       NOT NULL,
    pagado_en          DATETIME       NULL,
    creado_en          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_pedidos PRIMARY KEY (id),
    CONSTRAINT uk_pedidos_codigo UNIQUE (codigo),
    CONSTRAINT fk_pedidos_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT,
    CONSTRAINT ck_pedidos_estado CHECK (estado IN ('PENDIENTE_PAGO', 'PAGADO', 'REQUIERE_REVISION', 'ENTREGADO', 'VENCIDO', 'CANCELADO', 'REEMBOLSADO')),
    CONSTRAINT ck_pedidos_tipo_entrega CHECK (tipo_entrega IN ('RETIRO', 'ENVIO')),
    CONSTRAINT ck_pedidos_total CHECK (total >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Listado del panel: los pedidos de una perfumería, filtrados por estado y ordenados por fecha.
CREATE INDEX idx_pedidos_panel ON pedidos (perfumeria_id, estado, creado_en);

-- Nombre, mililitros y precio son copias: el pedido muestra lo que se cobró aunque después cambie el producto.
CREATE TABLE items_pedido (
    id              BIGINT            NOT NULL AUTO_INCREMENT,
    perfumeria_id   BIGINT            NOT NULL,
    pedido_id       BIGINT            NOT NULL,
    producto_id     BIGINT            NOT NULL,
    nombre_producto VARCHAR(150)      NOT NULL,
    mililitros      SMALLINT UNSIGNED NOT NULL,
    precio_unitario DECIMAL(12, 2)    NOT NULL,
    cantidad        SMALLINT UNSIGNED NOT NULL,
    creado_en       DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en  DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_items_pedido PRIMARY KEY (id),
    CONSTRAINT uk_items_pedido_pedido_producto UNIQUE (pedido_id, producto_id),
    CONSTRAINT fk_items_pedido_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT,
    CONSTRAINT fk_items_pedido_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id) ON DELETE RESTRICT,
    CONSTRAINT fk_items_pedido_producto FOREIGN KEY (producto_id) REFERENCES productos (id) ON DELETE RESTRICT,
    CONSTRAINT ck_items_pedido_precio CHECK (precio_unitario >= 0),
    CONSTRAINT ck_items_pedido_cantidad CHECK (cantidad > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Un pedido puede tener varios pagos (uno rechazado y después uno aprobado).
-- mp_pago_id único: base de la idempotencia del webhook (D-016).
CREATE TABLE pagos (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    perfumeria_id  BIGINT         NOT NULL,
    pedido_id      BIGINT         NOT NULL,
    mp_pago_id     VARCHAR(30)    NOT NULL,
    estado         VARCHAR(20)    NOT NULL,
    estado_detalle VARCHAR(100)   NULL,
    monto          DECIMAL(12, 2) NOT NULL,
    medio_pago     VARCHAR(50)    NULL,
    aprobado_en    DATETIME       NULL,
    creado_en      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_pagos PRIMARY KEY (id),
    CONSTRAINT uk_pagos_mp_pago_id UNIQUE (mp_pago_id),
    CONSTRAINT fk_pagos_perfumeria FOREIGN KEY (perfumeria_id) REFERENCES perfumerias (id) ON DELETE RESTRICT,
    CONSTRAINT fk_pagos_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id) ON DELETE RESTRICT,
    CONSTRAINT ck_pagos_estado CHECK (estado IN ('PENDIENTE', 'EN_PROCESO', 'APROBADO', 'RECHAZADO', 'CANCELADO', 'REEMBOLSADO', 'CONTRACARGO', 'EN_MEDIACION'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
