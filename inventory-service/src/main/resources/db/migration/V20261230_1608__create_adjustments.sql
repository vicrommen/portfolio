-- Adjustment aggregate: an operation that changes the units of the stocks of several products at once.
--
-- The invariants (for example, that there is at least one change) are validated by the domain, so they are not
-- repeated here as constraints.

CREATE TABLE adjustments (
    id         UUID        PRIMARY KEY,
    status     VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version    BIGINT      NOT NULL
);

-- The change of each stock in each adjustment: it joins both tables, and is identified by the two of them.
-- quantity_change is positive when units enter the stock and negative when they leave.
CREATE TABLE adjustment_changes (
    adjustment_id   UUID    NOT NULL REFERENCES adjustments (id),
    product_id      UUID    NOT NULL REFERENCES stocks (product_id),
    quantity_change INTEGER NOT NULL,
    PRIMARY KEY (adjustment_id, product_id)
);
