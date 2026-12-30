# ADR-0006: Pessimistic locking of stock adjustments

## Status

Accepted

## Context

There is one stock per product ([ADR-0001](0001-stock-identified-by-its-product.md)), so every movement of a product changes the same row. When many units of a product are bought at the same time, many adjustments of its stock are simultaneous. An adjustment can also change the stocks of several products, which only makes sense as a whole.

Root ADR-0036 detects concurrent changes with the version of the aggregate, and the operation that loses fails and is not retried. For adjustments, that would reject most of the simultaneous ones, although they are compatible: a movement is relative, so it is as valid after another movement as before it, as long as there are units left. This service deviates from it for the adjustments of a stock. It also deviates from its assumption that each transaction stores a single aggregate.

## Decision

- An adjustment of several products is applied to all of them or to none, in a single transaction. If a product has no stock, or not enough units, everything is rolled back.
- An adjustment locks the rows of its stocks when it loads them, before checking the units, and keeps the locks until its transaction ends. Simultaneous adjustments of the same product wait for each other and are applied one after another.
- The stocks are loaded with their locks in a single query, always sorted by the id of their product, whatever the order of the request. Two adjustments of the same products lock them in the same order, so they never block each other.
- The query repository offers this read as `findByIdsForUpdate`, apart from `findById`, which does not lock. It requires the transaction of its caller, since without one the locks would be released at once.
- Each stock is stored together with its movement, in the same transaction.
- The transaction of an adjustment lasts at most 2 seconds, including the wait for the locked stocks, which by default has no limit. A longer one fails and is rolled back. The limit is set in the use case, with `@Transactional(timeout = 2)`, and the API answers it with a `503` (root ADR-0046).
- `Stock.adjust` does not receive the version the client read: the client asks for a relative change, which does not depend on the quantity it saw.
- A reservation of the units of several products follows the same rules as an adjustment.
- Only adjustments and reservations lock the stock. Reads that do not change it never do.
- The write repositories of the stocks and of their movements have a `saveAll`, which sends the rows of several products to the database in one go, so that saving them does not take a round trip per product while they are locked. `save` only calls it with a single one.
- The stock still has a version, like every aggregate, and `save` still checks it.

## Consequences

- An adjustment is not rejected because another one of the same product was applied first, only because there are not enough units or the transaction lasted too long.
- A transaction that hangs with a stock locked does not leave the service without connections: those that wait for it fail and release theirs.
- An adjustment that failed because of the limit stored nothing, so it can be retried with the same id ([ADR-0004](0004-movement-ids-chosen-by-the-client.md)).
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
stock.adjust(expectedVersion, movement);   // rejected by any other movement since the client read it
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/Stock.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/Stock.java): `adjust`, which does not receive the version the client read.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockQueryRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockQueryRepository.java): `findByIdsForUpdate`, which loads the stocks locked.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/adjust/AdjustStocks.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/application/adjust/AdjustStocks.java): the use case, which adjusts every stock or none and limits the duration of the transaction.

## Related ADRs

- Overrides: [Root ADR-0036: Optimistic locking](../../../../docs/adrs/architecture/0036-optimistic-locking.md)
- [Root ADR-0035: Repositories](../../../../docs/adrs/architecture/0035-repositories.md)
- [Root ADR-0046: API error responses](../../../../docs/adrs/infrastructure/api/rest/0046-api-error-responses.md)
- [Root ADR-0044: Transactional application services](../../../../docs/adrs/architecture/application/0044-transactional-application-services.md)
- [ADR-0001: Stock identified by its product](0001-stock-identified-by-its-product.md)
- [ADR-0003: Stock movements stored apart](0003-stock-movements-stored-apart.md)
- [ADR-0004: Movement ids chosen by the client](0004-movement-ids-chosen-by-the-client.md)
