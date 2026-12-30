# ADR-0003: Stock movements stored apart

## Status

Accepted

## Context

The units that enter and leave a stock have to be recorded, and the recorded units must be the ones applied to the stock. Movements grow without limit and no rule of the stock needs the previous ones, so holding them in the aggregate would load the whole history on every change. As an independent aggregate, a movement could be stored with a quantity different from the one applied, and it would emit an event that repeats the one of the stock.

Root ADR-0035 gives repositories to aggregates only. This service deviates from it for the movements.

## Decision

- A movement is a `StockMovement`: an entity of the `Stock` aggregate, with an identity of its own, since two movements of the same units are different facts.
- The units of a stock only change through `Stock.adjust(movement)`, `Stock.reserve(movement)`, `Stock.confirm(movement, clock)` and `Stock.cancel(movement, clock)`. All of them receive the movement, not a loose quantity. A single operation covers entries and exits: the `QuantityChange` of the movement is positive when units enter and negative when they leave, and never zero.
- A movement has a `StockMovementStatus`: `PENDING` while its units are only reserved, `CONFIRMED` once they entered or left the stock, and `CANCELLED` if they never will. An adjustment does not wait for any confirmation, so its movement is created with `StockMovement.confirmed(...)`. A reservation waits for one, so it is not another entity, but a movement created with `StockMovement.pending(...)`.
- `adjust` changes the units in stock, never the reserved ones. It only accepts a `CONFIRMED` movement.
- `reserve` raises the reserved units, never those in stock. It only accepts a `PENDING` movement of units that leave. This is a rule of the operation, not of the movement, which does not know what it is used for.
- `confirm` lowers both the units in stock and the reserved ones, so the available ones do not change. It only accepts a `PENDING` movement of units that leave, the one that reserved them.
- `cancel` lowers only the reserved units, so they are available again. It accepts the same movements as `confirm`.
- All of them reject the movement of another product. `adjust` and `reserve` reject more units than the available ones, and take the moment of the update from the movement, which is created with them. `confirm` and `cancel` take it from the clock, since their movement was created when the units were reserved.
- The stock does not hold its movements. They are stored apart, through a repository of their own.
- A movement does not implement `Aggregate`: it returns no `Result` and emits no event. The stock emits the event, `StockAdjusted`, `StockReserved`, `StockReservationConfirmed` or `StockReservationCancelled`, which carries the id of the movement.
- The product, the change and the creation moment of a movement never change, so a mistake is corrected with another movement. Its status changes at most once, from `PENDING`: `confirm(clock)` and `cancel(clock)` return the movement in its new status, updated at the current moment of the clock. Since it changes, it has a version, like an aggregate (root ADR-0036). The caller applies the pending movement to the stock and stores the one returned.

## Consequences

- The recorded change is always the applied one, because it is the same object.
- Loading a stock costs the same whatever its history.
- The domain cannot guarantee that both the stock and the movement are stored: it depends on its caller.
- The sign is the only difference between an entry and an exit, so a wrong sign is not noticed.

## Examples

### Good: The stock is adjusted by the movement that is stored

```java
StockMovement movement = StockMovement.confirmed(movementId, productId, change, clock);
Result<Stock, StockEvent> result = stock.adjust(movement);
```

### Good: The pending movement is confirmed in the stock, and stored as confirmed

```java
Result<Stock, StockEvent> result = stock.confirm(movement, clock);
StockMovement confirmed = movement.confirm(clock);
```

### Bad: The change is given twice

```java
StockMovement movement = StockMovement.confirmed(movementId, productId, QuantityChange.of(5), clock);
stock.adjust(QuantityChange.of(3), clock);   // nothing relates it to the movement
```

### Bad: The stock holds its movements

```java
public record Stock(ProductId id, List<StockMovement> movements, ...) {   // grows without limit
}
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovement.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/movement/StockMovement.java): the entity.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/Stock.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/Stock.java): `adjust`, `reserve`, `confirm` and `cancel`, which apply a movement.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/event/StockAdjusted.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/event/StockAdjusted.java): the event of an adjustment, with the id of the movement.

## Related ADRs

- Overrides: [Root ADR-0035: Repositories](../../../../docs/adrs/architecture/0035-repositories.md)
- [Root ADR-0029: Operation results](../../../../docs/adrs/architecture/0029-operation-results.md)
- [ADR-0002: Stock registration](0002-stock-registration.md)
- [ADR-0004: Movement ids chosen by the client](0004-movement-ids-chosen-by-the-client.md)
