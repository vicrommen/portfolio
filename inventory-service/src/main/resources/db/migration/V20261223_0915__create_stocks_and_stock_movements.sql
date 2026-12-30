-- Stock aggregate: one row per product, identified by the id of its product.
--
-- Its movements are part of the aggregate but grow without limit, so they are stored in a table of
-- their own. Only their status is updated, once, so they have a version too. The foreign key can exist because both
-- tables belong to the same aggregate: a movement always belongs to a stock that is already stored.
--
-- The invariants (for example, that the quantity is not below zero) are validated by the domain, when
-- the stock is changed and when it is rebuilt from this table, so they are not repeated here as
-- constraints.
--
-- Text lengths follow the standard text sizes (ADR-0025): SHORT 100.

-- quantity has every unit in stock, also those reserved, which are never more than it.
CREATE TABLE stocks (
    product_id   UUID         PRIMARY KEY,
    product_name VARCHAR(100) NOT NULL,
    quantity     INTEGER      NOT NULL,
    reserved     INTEGER      NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    version      BIGINT       NOT NULL
);

-- quantity_change is positive when units enter the stock and negative when they leave.
-- The movements of an operation on several products share their id, so the key includes the product.
CREATE TABLE stock_movements (
    id              UUID        NOT NULL,
    product_id      UUID        NOT NULL REFERENCES stocks (product_id),
    quantity_change INTEGER     NOT NULL,
    status          VARCHAR(30) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,
    version         BIGINT      NOT NULL,
    PRIMARY KEY (product_id, id)
);

-- The movements of a product by creation date, with the id as the last sort criterion (ADR-0063).
CREATE INDEX stock_movements_product_id_created_at_idx ON stock_movements (product_id, created_at, id);
