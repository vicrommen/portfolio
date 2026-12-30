-- Stock aggregate: one row per product, identified by the id of its product.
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
