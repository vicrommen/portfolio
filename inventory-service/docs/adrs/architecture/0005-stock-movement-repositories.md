# ADR-0005: Stock movement repositories

## Status

Accepted

## Context

Movements are stored apart from their stock, through repositories of their own ([ADR-0003](0003-stock-movements-stored-apart.md)). Root ADR-0035 and root ADR-0039 define the ports of an aggregate: `save` returns it with its new version, and `search` only receives a criteria.

A movement is not an aggregate: it has no version and never changes. It also makes no sense outside its product, and if the product were one more filter of the criteria, a search could forget it and go through the movements of every product. This service deviates from both root ADRs for the movements.

## Decision

- The ports are `StockMovementRepository` and `StockMovementQueryRepository`, in `domain.movement`, next to the entity.
- `search(ProductId, ValidatedCriteria)` receives the product first, so movements are never searched without it. The product is not a field of the criteria: the adapter adds it as a filter to the validated criteria, as root ADR-0062 defines.
- `findById(ProductId, StockMovementId)` receives the product too, since the movements of an operation on several products share their id ([ADR-0004](0004-movement-ids-chosen-by-the-client.md)).
- `findByIds(Set<ProductId>, StockMovementId)` returns the movements of an operation on those products in a single query, which uses the primary key.
- `save(StockMovement)` only inserts, and returns nothing: the stored movement is the given one.
- A movement whose product and id are already stored is rejected by the database, and the stored one is kept. The JPA entity implements `Persistable` and is always new, so Spring Data inserts it; otherwise, it would overwrite the stored movement.

## Consequences

- Forgetting the product does not compile.
- Movements of several products cannot be searched at once.
- A stored movement cannot be changed through its repository.
- Movements do not have the same ports as the aggregates.

## Examples

### Good: The product is required by the port

```java
Page<StockMovement> search(ProductId productId, ValidatedCriteria criteria);
```

### Bad: The product is one more filter

```java
Page<StockMovement> search(ValidatedCriteria criteria);   // may have no filter by product
```

### Bad: Saving returns the movement

```java
StockMovement save(StockMovement movement);   // the same one: it has no version to return
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovementQueryRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovementQueryRepository.java): read port, searched within a product.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockMovementQueryRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockMovementQueryRepository.java): read adapter, which adds the product to the criteria.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovementRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovementRepository.java): write port, which only inserts.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/StockMovementEntity.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/StockMovementEntity.java): the entity that is always new.

## Related ADRs

- Overrides: [Root ADR-0035: Repositories](../../../../docs/adrs/architecture/0035-repositories.md)
- Overrides: [Root ADR-0039: Search criteria](../../../../docs/adrs/architecture/0039-search-criteria.md)
- [Root ADR-0062: Search field white lists](../../../../docs/adrs/architecture/application/0062-search-field-white-lists.md)
- [ADR-0003: Stock movements stored apart](0003-stock-movements-stored-apart.md)
- [ADR-0004: Movement ids chosen by the client](0004-movement-ids-chosen-by-the-client.md)
