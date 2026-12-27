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

-- The indexes follow the searches of the catalog. The id is always the last sort criterion (ADR-0063), so
-- it is the last column of those that also serve sorted pages.

-- Names that contain a text, ignoring case: lower(name) like '%text%'. A B-tree cannot find a text in the
-- middle of a value; a trigram index can, for texts of three characters or more. pg_trgm is a trusted
-- extension: the owner of the database can create it without being a superuser.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX products_lower_name_trgm_idx ON products USING gin (lower(name) gin_trgm_ops);

-- Descriptions that contain a text, ignoring case, like the names. They have no B-tree: a description can
-- be larger than the largest entry a B-tree admits (about 2700 bytes), and storing it would fail.
CREATE INDEX products_lower_description_trgm_idx ON products USING gin (lower(description) gin_trgm_ops);

-- Products sorted by name.
CREATE INDEX products_name_idx ON products (name, id);

-- Products in a range of prices, and sorted by price.
CREATE INDEX products_price_amount_idx ON products (price_amount, id);

-- Products in a status, by id, the order of a search without sorts.
CREATE INDEX products_status_idx ON products (status, id);
