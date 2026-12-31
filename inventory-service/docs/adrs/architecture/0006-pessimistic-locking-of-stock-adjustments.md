# ADR-0006: Pessimistic locking of stock adjustments

## Status

Accepted

## Context

There is one stock per product ([ADR-0001](0001-stock-identified-by-its-product.md)), so every adjustment of a product changes the same row. When many units of a product are bought at the same time, many adjustments of its stock are simultaneous. An adjustment can also change the stocks of several products at once ([ADR-0003](0003-stock-units-changed-by-adjustments.md)).

Root ADR-0036 detects concurrent changes with the version of the aggregate, and the operation that loses fails and is not retried. For adjustments, that would reject most of the simultaneous ones, although they are compatible: a change is relative, so it is as valid after another one as before it, as long as there are units left. This service deviates from it for the adjustments of a stock. It also deviates from its assumption that each transaction stores a single aggregate.

## Decision

- These rules apply to every operation that changes the units of the stocks: adjusting them, reserving them, and confirming or cancelling a reservation.
- An adjustment locks the rows of its stocks when it loads them, before checking the units, and keeps the locks until its transaction ends. Simultaneous adjustments of the same product wait for each other and are applied one after another.
- The stocks are loaded with their locks in a single query, always sorted by the id of their product, whatever the order of the request. Two adjustments of the same products lock them in the same order, so they never block each other.
- The query repository of the stocks offers this read as `findByIdsForUpdate`, apart from `findById`, which does not lock. The one of the adjustments offers `findByIdForUpdate`, which locks a stored adjustment first and then its stocks, in the same order. Both require the transaction of their caller, since without one the locks would be released at once.
- The adjustment and the units of its stocks are stored in the same transaction ([ADR-0005](0005-adjustments-stored-with-the-units-of-their-stocks.md)).
- The transaction of an adjustment lasts at most 2 seconds, including the wait for the locked stocks, which by default has no limit. A longer one fails and is rolled back. `AdjustStocks` sets the limit with `@Transactional(timeout = 2)`, and the API answers it with a `503` (root ADR-0046). `ReserveStock` runs in the transaction of its command, which has the same limit (root ADR-0125).
- `Adjustment.adjust` does not receive the version of the stocks that the client read: the client asks for a relative change, which does not depend on the quantity it saw.
- Only these operations lock the stocks. Reads that do not change them never do.
- The stock still has a version, like every aggregate. An adjustment increments it, so renaming a stock based on an older version still fails.

## Consequences

- An adjustment is not rejected because another one of the same product was applied first, only because there are not enough units or the transaction lasted too long.
- A transaction that hangs with a stock locked does not leave the service without connections: those that wait for it fail and release theirs.
- An adjustment that failed because of the limit stored nothing, so it can be retried with the same id ([ADR-0004](0004-adjustment-ids-chosen-by-the-caller.md)).
- The limit applies to the whole adjustment, whatever the number of its products. It does not tell a long wait for a lock from a slow operation.
- Units cannot be oversold: each adjustment checks the quantity left by the previous one.
- Adjustments of the same product are applied one at a time, so each one waits for those before it, holding a database connection. Their transactions have to be short.
- An adjustment of several products holds the locks of all of them, so it delays the adjustments of any of them.
- Adjustments of different products do not wait for each other.
- The lock needs the primary database, not a read replica.

## Examples

### Good: The rows are locked, in a fixed order, when the stocks are loaded to adjust them

```sql
SELECT * FROM stocks WHERE product_id IN (?, ?) ORDER BY product_id FOR UPDATE;   -- the next adjustment of any of them waits here
```

### Bad: The rows are locked in the order of the request

```sql
SELECT * FROM stocks WHERE product_id = 'A' FOR UPDATE;   -- while another adjustment locks B
SELECT * FROM stocks WHERE product_id = 'B' FOR UPDATE;   -- and then waits for A: neither can go on
```

### Bad: The stock is loaded without a lock

```sql
SELECT * FROM stocks WHERE product_id = ?;              -- two adjustments load the same version
UPDATE stocks SET ... WHERE product_id = ? AND version = ?;   -- the second one fails
```

### Bad: The adjustment depends on the version the client read

```java
Adjustment.adjust(id, changes, stocks, expectedVersions, clock);   // rejected by any other adjustment since the client read them
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockQueryRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockQueryRepository.java): `findByIdsForUpdate`, which loads the stocks locked.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/persistence/postgresql/PostgreSqlAdjustmentQueryRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/persistence/postgresql/PostgreSqlAdjustmentQueryRepository.java): `findByIdForUpdate`, which locks an adjustment and its stocks.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/application/adjust/AdjustStocks.java](../../../src/main/java/com/vromero/portfolio/inventory_service/adjustment/application/adjust/AdjustStocks.java): the use case, which loads the stocks locked and limits the duration of the transaction.

## Related ADRs

- Overrides: [Root ADR-0036: Optimistic locking](../../../../docs/adrs/architecture/0036-optimistic-locking.md)
- [Root ADR-0035: Repositories](../../../../docs/adrs/architecture/0035-repositories.md)
- [Root ADR-0046: API error responses](../../../../docs/adrs/infrastructure/api/rest/0046-api-error-responses.md)
- [Root ADR-0044: Transactional application services](../../../../docs/adrs/architecture/application/0044-transactional-application-services.md)
- [Root ADR-0125: Command processing](../../../../docs/adrs/architecture/application/0125-command-processing.md)
- [ADR-0001: Stock identified by its product](0001-stock-identified-by-its-product.md)
- [ADR-0003: Stock units changed by adjustments](0003-stock-units-changed-by-adjustments.md)
- [ADR-0004: Adjustment ids chosen by the caller](0004-adjustment-ids-chosen-by-the-caller.md)
- [ADR-0005: Adjustments stored with the units of their stocks](0005-adjustments-stored-with-the-units-of-their-stocks.md)
