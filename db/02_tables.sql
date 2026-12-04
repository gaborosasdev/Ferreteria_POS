SET search_path TO hardware_store, public, extensions;

-- 1. Usuarios del sistema (administradores, vendedores y clientes con cuenta)
CREATE TABLE app_user (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,          -- hash de bcrypt, nunca la contraseña
    role          user_role    NOT NULL DEFAULT 'customer',
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_app_user_email CHECK (email LIKE '%_@_%')
);

-- 2. Categorías de productos
CREATE TABLE category (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(80)  NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 3. Proveedores
CREATE TABLE supplier (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(120) NOT NULL UNIQUE,
    phone      VARCHAR(20),
    email      VARCHAR(150),
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 4. Productos
CREATE TABLE product (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku         VARCHAR(40)   NOT NULL UNIQUE,       -- código interno o de barras
    name        VARCHAR(150)  NOT NULL,
    description TEXT,
    price       NUMERIC(10,2) NOT NULL CHECK (price >= 0),
    cost        NUMERIC(10,2) CHECK (cost >= 0),     -- costo de compra, para utilidad
    stock       NUMERIC(12,3) NOT NULL DEFAULT 0 CHECK (stock >= 0),
    min_stock   NUMERIC(12,3) NOT NULL DEFAULT 0 CHECK (min_stock >= 0),
    unit        VARCHAR(20)   NOT NULL DEFAULT 'piece', -- piece, meter, kg, liter
    category_id BIGINT        NOT NULL REFERENCES category (id) ON DELETE RESTRICT,
    supplier_id BIGINT        REFERENCES supplier (id) ON DELETE SET NULL,
    active      BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- 5. Clientes (pueden o no tener cuenta en app_user)
CREATE TABLE customer (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(120) NOT NULL,
    phone      VARCHAR(20),
    email      VARCHAR(150),
    user_id    BIGINT UNIQUE REFERENCES app_user (id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 6. Ventas (encabezado)
CREATE TABLE sale (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sale_date      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    total          NUMERIC(12,2)  NOT NULL DEFAULT 0 CHECK (total >= 0),
    payment_method payment_method NOT NULL DEFAULT 'cash',
    status         sale_status    NOT NULL DEFAULT 'completed',
    user_id        BIGINT NOT NULL REFERENCES app_user (id) ON DELETE RESTRICT, -- vendedor (seller)
    customer_id    BIGINT REFERENCES customer (id) ON DELETE SET NULL
);

-- 7. Detalle de venta (un renglón por producto)
CREATE TABLE sale_detail (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sale_id     BIGINT        NOT NULL REFERENCES sale (id) ON DELETE CASCADE,
    product_id  BIGINT        NOT NULL REFERENCES product (id) ON DELETE RESTRICT,
    quantity    NUMERIC(12,3) NOT NULL CHECK (quantity > 0),
    unit_price  NUMERIC(10,2) NOT NULL CHECK (unit_price >= 0), -- precio al momento de la venta
    subtotal    NUMERIC(14,2) GENERATED ALWAYS AS (round(quantity * unit_price, 2)) STORED,
    CONSTRAINT uq_sale_detail_product UNIQUE (sale_id, product_id)
);

-- 8. Conversaciones del chatbot
CREATE TABLE conversation (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id      BIGINT REFERENCES customer (id) ON DELETE SET NULL, -- NULL = visitante anónimo
    assigned_user_id BIGINT REFERENCES app_user (id) ON DELETE SET NULL, -- vendedor si se transfiere
    status           conversation_status NOT NULL DEFAULT 'open',
    summary          TEXT,                    -- resumen de la parte antigua para el modelo
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 9. Mensajes del chat
CREATE TABLE message (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id BIGINT       NOT NULL REFERENCES conversation (id) ON DELETE CASCADE,
    role            message_role NOT NULL,
    sender_user_id  BIGINT REFERENCES app_user (id) ON DELETE RESTRICT,
    content         TEXT         NOT NULL CHECK (length(trim(content)) > 0),
    metadata        JSONB        NOT NULL DEFAULT '{}'::jsonb, -- herramientas usadas, productos citados, etc.
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_message_seller CHECK (role <> 'seller' OR sender_user_id IS NOT NULL)
);
