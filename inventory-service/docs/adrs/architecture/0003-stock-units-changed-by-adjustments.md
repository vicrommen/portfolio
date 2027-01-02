# ADR-0003: Stock units changed by adjustments

## Status

Accepted

## Context

An operation can change the units of several products at once (for example, reserving those of an order), and it only makes sense as a whole: if a product has not enough units, none of them changes. No stock can protect that rule, since each one only knows its own product, so without an aggregate for the operation every use case would have to coordinate the stocks. The changes also have to be recorded, and the recorded units must be the ones applied.

## Decision

- An operation on the units is an `Adjustment`: an aggregate with an id, a status, the change of each product (`StockChanges`) and the stocks of those products.
- The units of a stock only change through an adjustment. `Stock` is still an aggregate, but its operations only register and rename it.
- Inside an adjustment, each stock is an `AdjustedStock`: an entity with only its product and its units. The operations that change them are package-private, so only the adjustment calls them.
- A new adjustment receives the stocks (`List<Stock>`) and changes all of them or none. It fails if a product has no stock.
  - `Adjustment.adjust` changes the units in stock at once. A single operation covers entries and exits: each change is positive when units enter and negative when they leave, and never zero.
  - `Adjustment.reserve` raises the reserved units, never those in stock. It only accepts units that leave.
  - Both reject more units than the available ones.
- An adjustment has a single status for all its products, an `AdjustmentStatus`: `CONFIRMED` when its units entered or left the stocks, `PENDING` while they are only reserved, and `CANCELLED` once it is undone. `adjust` creates it confirmed and `reserve` creates it pending.
- `confirm` takes the reserved units of a pending adjustment from the stocks. It fails if the adjustment is cancelled.
- `cancel` undoes an adjustment, and what it does depends on its status:
  - Pending: its units are no longer reserved, and those in stock stay the same.
  - Confirmed: each change is reverted in the units in stock, so those that left enter again, and the reserved ones stay the same. It rejects the same as `adjust`: more units than the available ones, or than the stock can hold.
- Repeating `confirm` or `cancel` changes nothing.
- The products and their changes never change, so a mistake is corrected with another adjustment.
- Each operation emits a single event, whatever the number of products: `AdjustmentApplied`, `AdjustmentReserved`, `AdjustmentConfirmed` or `AdjustmentCancelled`. It carries the change of each product, but not the units left in its stock: the events of different adjustments are not published in order, so a consumer could not tell which units are the last ones.

## Consequences

- The rule of changing every stock or none is in the domain, tested without a database.
- The recorded change is always the applied one, and loading a stock costs the same whatever its history.
- A consumer that needs the units of a stock has to ask for them.
- The sign is the only difference between an entry and an exit, so a wrong sign is not noticed by `adjust`.
- The same operation undoes a reservation that was not completed and one that was, so its caller does not need to know the status of the adjustment.
- Any confirmed adjustment can be cancelled, also one created by `adjust`.
- An adjustment is confirmed or cancelled as a whole, never for some of its products.
- A change stored in one transaction covers several stocks, which has consequences for their locks ([ADR-0006](0006-pessimistic-locking-of-stock-adjustments.md)).

## Examples

### Good: Every stock is changed by a single adjustment

```java
Result<Adjustment, AdjustmentEvent> result = Adjustment.reserve(id, changes, stocks, clock);   // all of them or none
```

### Good: The reservation is confirmed as a whole

```java
Result<Adjustment, AdjustmentEvent> result = adjustment.confirm(clock);
```

### Bad: The use case coordinates the stocks

```java
for (Stock stock : stocks) {
    stock.reserve(changes.changeOf(stock.id()));   // nothing in the domain ties them together
}
```

### Bad: The event carries the units left

```json
{ "adjustmentId": "...", "changes": [{ "productId": "...", "change": -2, "quantity": 8 }] }
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/domain/Adjustment.java](../../../src/main/java/com/vromero/portfolio/inventory_service/adjustment/domain/Adjustment.java): the aggregate and its four operations.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/domain/AdjustedStock.java](../../../src/main/java/com/vromero/portfolio/inventory_service/adjustment/domain/AdjustedStock.java): a stock as the adjustment sees it.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/domain/event/AdjustmentEvent.java](../../../src/main/java/com/vromero/portfolio/inventory_service/adjustment/domain/event/AdjustmentEvent.java): what the events carry.

## Related ADRs

- [Root ADR-0028: Immutable aggregates](../../../../docs/adrs/architecture/0028-immutable-aggregates.md)
- [Root ADR-0030: Domain events](../../../../docs/adrs/architecture/0030-domain-events.md)
- [Root ADR-0031: Idempotent operations](../../../../docs/adrs/architecture/0031-idempotent-operations.md)
- [ADR-0002: Stock registration](0002-stock-registration.md)
- [ADR-0004: Adjustment ids chosen by the caller](0004-adjustment-ids-chosen-by-the-caller.md)
- [ADR-0005: Adjustments stored with the units of their stocks](0005-adjustments-stored-with-the-units-of-their-stocks.md)
