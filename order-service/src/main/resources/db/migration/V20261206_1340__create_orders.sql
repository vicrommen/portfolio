-- Order aggregate: one row per order. The table is "orders" because "order" is a reserved word.
--
-- The lines are value objects that are always loaded and saved with their order, so they are stored
-- as a JSON array in the row instead of in a child table. The invariants of the order (including
-- that the total is the total of its lines) are validated by the domain, when it is changed and when
-- it is rebuilt from this table, so they are not repeated here as constraints.
--
-- Text lengths follow the standard text sizes (ADR-0025): SHORT 100, MEDIUM 255, LONG 2000.

CREATE TABLE orders (
    id                   UUID           PRIMARY KEY,
    customer_id          UUID           NOT NULL,
    status               VARCHAR(30)    NOT NULL,
    lines                JSONB          NOT NULL,
    total_amount         NUMERIC(19, 4) NOT NULL,
    total_currency       CHAR(3)        NOT NULL,
    shipping_line1       VARCHAR(255)   NOT NULL,
    shipping_line2       VARCHAR(255),
    shipping_city        VARCHAR(100)   NOT NULL,
    shipping_region      VARCHAR(100),
    shipping_postal_code VARCHAR(100)   NOT NULL,
    shipping_country     CHAR(2)        NOT NULL,
    cancellation_reason  VARCHAR(2000),
    rejection_reason     VARCHAR(2000),
    created_at           TIMESTAMPTZ    NOT NULL,
    updated_at           TIMESTAMPTZ    NOT NULL,
    version              BIGINT         NOT NULL
);

-- The orders of a customer by creation date, with the id as the last sort criterion (ADR-0039).
CREATE INDEX orders_customer_id_created_at_idx ON orders (customer_id, created_at, id);
