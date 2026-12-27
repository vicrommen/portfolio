-- Product aggregate: one row per product of the catalog, whatever its status: a discontinued product
-- keeps its row, since it can be enabled again.
--
-- The invariants (for example, that the price is above zero) are validated by the domain, when the
-- product is changed and when it is rebuilt from this table, so they are not repeated here as
-- constraints.
--
-- Text lengths follow the standard text sizes (ADR-0025): SHORT 100, LONG 2000.

CREATE TABLE products (
    id             UUID           PRIMARY KEY,
    name           VARCHAR(100)   NOT NULL,
    description    VARCHAR(2000)  NOT NULL,
    price_amount   NUMERIC(19, 4) NOT NULL,
    price_currency CHAR(3)        NOT NULL,
    status         VARCHAR(30)    NOT NULL,
    created_at     TIMESTAMPTZ    NOT NULL,
    updated_at     TIMESTAMPTZ    NOT NULL,
    version        BIGINT         NOT NULL
);
