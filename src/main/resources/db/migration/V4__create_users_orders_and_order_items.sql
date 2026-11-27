CREATE TABLE users
(
    id            BIGSERIAL PRIMARY KEY,
    full_name     VARCHAR(150) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone         VARCHAR(20),
    role          VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER'
        CHECK (role IN ('ADMIN', 'STAFF', 'CUSTOMER')),
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'BLOCKED')),
    address       TEXT,
    last_login_at TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE orders
(
    id               BIGSERIAL PRIMARY KEY,
    order_code       VARCHAR(50) UNIQUE NOT NULL,
    customer_id      BIGINT,
    status           VARCHAR(30)    NOT NULL,
    subtotal         NUMERIC(12, 2) NOT NULL,
    discount_amount  NUMERIC(12, 2)          DEFAULT 0,
    shipping_fee     NUMERIC(12, 2)          DEFAULT 0,
    total_amount     NUMERIC(12, 2) NOT NULL,
    payment_method   VARCHAR(30)    NOT NULL DEFAULT 'COD'
        CHECK (payment_method IN ('COD', 'BANK_TRANSFER', 'CREDIT_CARD', 'E_WALLET')),
    payment_status   VARCHAR(30)    NOT NULL DEFAULT 'PENDING'
        CHECK (payment_status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED', 'CANCELLED')),
    shipping_address TEXT,
    note             TEXT,
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES users (id)
);

CREATE TABLE order_items
(
    id          BIGSERIAL PRIMARY KEY,
    order_id    BIGINT         NOT NULL,
    product_id  BIGINT         NOT NULL,
    quantity    INTEGER        NOT NULL,
    unit_price  NUMERIC(12, 2) NOT NULL,
    total_price NUMERIC(12, 2) NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id)
);
