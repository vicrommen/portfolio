# ADR-0005: Adjustments stored with the units of their stocks

## Status

Accepted

## Context

An adjustment changes the units of several stocks ([ADR-0003](0003-stock-units-changed-by-adjustments.md)), whose rows also belong to the `Stock` aggregate, with its name and its dates. If the use case stored the adjustment and the stocks apart, it could forget one of them. If each aggregate had its own JPA entity for the same row, Hibernate would hold two copies of it in a transaction, and changing one would leave the other outdated.

Root ADR-0035 gives each aggregate its own rows, with a query repository that has a `search`, and root ADR-0037 keeps each persistence entity package-private. This service deviates from them for the adjustments.

## Decision

- `AdjustmentRepository.save` stores the adjustment together with the units of its stocks. The use case never saves the stocks.
- The changes are rows of `adjustment_changes`, which joins `adjustments` and `stocks` and is identified by both. They are inserted with their adjustment and never updated.
- There is a single JPA entity per table. `StockEntity` is public, so that the adapter of the adjustments changes the units in the same instance that the lock loaded. It is the only entity used outside its package.
- The units replace the stored ones without comparing them, so the rows must have been locked when they were loaded ([ADR-0006](0006-pessimistic-locking-of-stock-adjustments.md)). `save` requires the transaction of its caller, since without one nothing is locked.
- `AdjustmentQueryRepository` rebuilds an adjustment with its stocks as they are now. `findById` locks nothing, and `findByIdForUpdate` locks the adjustment and then its stocks, to confirm or cancel it. It has no `search`, since no use case needs it.
- Storing an adjustment does not take a round trip to the database per product: Hibernate sends the rows of each table in batches of 50.

## Consequences

- An adjustment is never stored without its units, nor the units without their adjustment.
- The history of a product is in the adjustments that changed it.
- The stocks of a stored adjustment show their current units, not those they had when it was applied.
- The adapter of the adjustments depends on the persistence package of the stocks.
- Locked stocks are held for a time that hardly grows with the number of products.

## Examples

### Good: The adjustment stores everything it changed

```java
Adjustment saved = adjustmentRepository.save(result.value());
```

### Bad: The use case stores each part

```java
adjustmentRepository.save(adjustment);
stockRepository.save(stock);   // nothing fails if it is forgotten
```

### Bad: Another entity for the same row

```java
@Entity
@Table(name = "stocks")
class AdjustedStockEntity {   // a second copy of the row that StockEntity already holds
}
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/persistence/postgresql/PostgreSqlAdjustmentRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/persistence/postgresql/PostgreSqlAdjustmentRepository.java): stores the adjustment and the units.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/persistence/postgresql/AdjustmentChangeEntity.java](../../../src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/persistence/postgresql/AdjustmentChangeEntity.java): the row that joins an adjustment and a stock.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/StockEntity.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/StockEntity.java): the public entity that both adapters share.

## Related ADRs

- Overrides: [Root ADR-0035: Repositories](../../../../docs/adrs/architecture/0035-repositories.md)
- Overrides: [Root ADR-0037: Persistence mappers](../../../../docs/adrs/infrastructure/database/0037-persistence-mappers.md)
- [ADR-0003: Stock units changed by adjustments](0003-stock-units-changed-by-adjustments.md)
- [ADR-0006: Pessimistic locking of stock adjustments](0006-pessimistic-locking-of-stock-adjustments.md)
