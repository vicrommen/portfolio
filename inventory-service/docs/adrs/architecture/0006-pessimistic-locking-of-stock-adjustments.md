# ADR-0006: Pessimistic locking of stock adjustments

## Status

Accepted

## Context

There is one stock per product ([ADR-0001](0001-stock-identified-by-its-product.md)), so every movement of a product changes the same row. When many units of a product are bought at the same time, many adjustments of its stock are simultaneous.

Root ADR-0036 detects concurrent changes with the version of the aggregate, and the operation that loses fails and is not retried. For adjustments, that would reject most of the simultaneous ones, although they are compatible: a movement is relative, so it is as valid after another movement as before it, as long as there are units left. This service deviates from it for the adjustments of a stock.

## Decision

- An adjustment locks the row of the stock when it loads it, before checking the units, and keeps the lock until its transaction ends. Simultaneous adjustments of the same product wait for each other and are applied one after another.
- The stock is loaded with its lock, adjusted and stored, together with the movement, in the same transaction.
- `Stock.adjust` does not receive the version the client read: the client asks for a relative change, which does not depend on the quantity it saw.
- Only adjustments lock the stock. Reads that do not change it never do.
- The stock still has a version, like every aggregate, and `save` still checks it.

## Consequences

- An adjustment is not rejected because another one of the same product was applied first, only because there are not enough units.
- Units cannot be oversold: each adjustment checks the quantity left by the previous one.
- Adjustments of the same product are applied one at a time, so each one waits for those before it, holding a database connection. Their transactions have to be short.
- Adjustments of different products do not wait for each other.
- The lock needs the primary database, not a read replica.

## Examples

### Good: The row is locked when the stock is loaded to adjust it

```sql
SELECT * FROM stocks WHERE product_id = ? FOR UPDATE;   -- the next adjustment of the product waits here
```

### Bad: The stock is loaded without a lock

```sql
SELECT * FROM stocks WHERE product_id = ?;              -- two adjustments load the same version
UPDATE stocks SET ... WHERE product_id = ? AND version = ?;   -- the second one fails
```

### Bad: The adjustment depends on the version the client read

```java
stock.adjust(expectedVersion, movement);   // rejected by any other movement since the client read it
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/Stock.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/Stock.java): `adjust`, which does not receive the version the client read.

## Related ADRs

- Overrides: [Root ADR-0036: Optimistic locking](../../../../docs/adrs/architecture/0036-optimistic-locking.md)
- [Root ADR-0044: Transactional application services](../../../../docs/adrs/architecture/application/0044-transactional-application-services.md)
- [ADR-0001: Stock identified by its product](0001-stock-identified-by-its-product.md)
- [ADR-0003: Stock movements stored apart](0003-stock-movements-stored-apart.md)
