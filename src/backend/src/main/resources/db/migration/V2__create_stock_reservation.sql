CREATE TABLE stock_item
(
    sku          VARCHAR(64) PRIMARY KEY,
    product_name VARCHAR(200) NOT NULL,
    on_hand      INTEGER      NOT NULL CHECK (on_hand >= 0),
    allocated    INTEGER      NOT NULL,
    version      BIGINT       NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_stock_item_allocated CHECK (allocated >= 0 AND allocated <= on_hand)
);

CREATE TABLE stock_reservation
(
    id            UUID PRIMARY KEY,
    sku           VARCHAR(64) NOT NULL REFERENCES stock_item (sku),
    customer_code VARCHAR(64) NOT NULL,
    quantity      INTEGER     NOT NULL CHECK (quantity > 0),
    note          VARCHAR(500),
    version       BIGINT      NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL,
    updated_at    TIMESTAMPTZ NOT NULL
);

-- Usato dalla regola sulla quota per cliente (somma per SKU e cliente) e dai filtri di ricerca
CREATE INDEX idx_stock_reservation_sku_customer ON stock_reservation (sku, customer_code);
