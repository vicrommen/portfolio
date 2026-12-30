# ADR-0005: Stock movement repositories

## Status

Accepted

## Context

Movements are stored apart from their stock, through repositories of their own ([ADR-0003](0003-stock-movements-stored-apart.md)). Root ADR-0035 gives repositories to aggregates only, and root ADR-0039 defines a `search` that only receives a criteria.

A movement is not an aggregate, but it is stored on its own and its status changes, so two operations can change it at the same time. Its id is chosen by the client, so it is always set and does not tell a new movement from a stored one. It also makes no sense outside its product, and if the product were one more filter of the criteria, a search could forget it and go through the movements of every product. This service deviates from both root ADRs for the movements.

## Decision

- The ports are `StockMovementRepository` and `StockMovementQueryRepository`, in `domain.movement`, next to the entity.
- `search(ProductId, ValidatedCriteria)` receives the product first, so movements are never searched without it. The product is not a field of the criteria: the adapter adds it as a filter to the validated criteria, as root ADR-0062 defines.
- `findById(ProductId, StockMovementId)` receives the product too, since the movements of an operation on several products share their id ([ADR-0004](0004-movement-ids-chosen-by-the-client.md)).
- `findByIds(Set<ProductId>, StockMovementId)` returns the movements of an operation on those products in a single query, which uses the primary key.
- `saveAll(List<StockMovement>)` stores the movements of an operation in one go, and `save` only calls it with a single movement. It works like the one of an aggregate, with the version of the movement ([root ADR-0036](../../../../docs/adrs/architecture/0036-optimistic-locking.md)): without a version it is inserted, and with one it is updated only if it is still the stored one. It returns the movements with their new versions, in the same order.
- A new movement whose product and id are already stored is rejected by the database, and the stored one is kept.

## Consequences

- Forgetting the product does not compile.
- Movements of several products cannot be searched at once.
- A movement cannot be confirmed and cancelled at the same time: the second one fails.
- A repeated id never overwrites a stored movement.
- Movements are saved like aggregates, but not searched like them.

## Examples

### Good: The product is required by the port

```java
Page<StockMovement> search(ProductId productId, ValidatedCriteria criteria);
```

### Bad: The product is one more filter

```java
Page<StockMovement> search(ValidatedCriteria criteria);   // may have no filter by product
```

### Good: The same method stores a new movement and its change of status

```java
StockMovement pending = stockMovementRepository.save(StockMovement.pending(id, productId, change, clock));   // inserted
stockMovementRepository.save(pending.confirm(clock));                                                        // updated
```

### Bad: The entity has no version

```java
class StockMovementEntity {   // its id is always set, so a new movement would overwrite the stored one

    @EmbeddedId
    private StockMovementEntityId id;
}
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovementQueryRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovementQueryRepository.java): read port, searched within a product.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockMovementQueryRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockMovementQueryRepository.java): read adapter, which adds the product to the criteria.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovementRepository.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovementRepository.java): write port.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/StockMovementEntity.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/StockMovementEntity.java): the entity, with its version.

## Related ADRs

- Overrides: [Root ADR-0035: Repositories](../../../../docs/adrs/architecture/0035-repositories.md)
- Overrides: [Root ADR-0039: Search criteria](../../../../docs/adrs/architecture/0039-search-criteria.md)
- [Root ADR-0036: Optimistic locking](../../../../docs/adrs/architecture/0036-optimistic-locking.md)
- [Root ADR-0062: Search field white lists](../../../../docs/adrs/architecture/application/0062-search-field-white-lists.md)
- [ADR-0003: Stock movements stored apart](0003-stock-movements-stored-apart.md)
- [ADR-0004: Movement ids chosen by the client](0004-movement-ids-chosen-by-the-client.md)
