# ADR-0002: Stock registration

## Status

Accepted

## Context

A stock has to exist before units can enter or leave it. If it could be created with units, part of its quantity would not come from any adjustment. The stock is also shown with the name of its product, which this service does not manage.

Root ADR-0031 lets the factory of an aggregate create a new one, with a new identifier, on every call. The stock is identified by its product ([ADR-0001](0001-stock-identified-by-its-product.md)), so registering a product twice does not create two stocks. This service deviates from root ADR-0031 only on that point.

Two registrations of a product can also be simultaneous. If the use case looked for the stock before storing it, neither would find it, and the second one would fail. So this service also deviates from root ADR-0035, whose write repositories only have `save`.

## Decision

- A stock is created by `Stock.register(productId, productName, clock)`, which receives only the data of the product, never a quantity.
- It is registered when catalog-service publishes that the product was created (`product.created.v1`), never through an endpoint: a stock exists only for a product of the catalog.
- A registered stock has no units (`Quantity.zero()`). Its units are only changed afterwards, by adjustments ([ADR-0003](0003-stock-units-changed-by-adjustments.md)).
- The stock keeps a copy of the product name, to be shown without asking another service for it. It is updated when catalog-service publishes that the name of the product changed (`product.updated.v1`), with `Stock.rename(newProductName, clock)`. The copy may be outdated until then, so no rule is based on it.
- `register` does not know whether the product already has a stock: called again with the same product, it returns another instance of the same stock, without units. The use case does not look for the stock first: it stores the new one with `saveIfAbsent`.
- `StockRepository.saveIfAbsent` stores the stock only if its product has none, in a single statement that waits for a simultaneous registration. It returns empty if the product already has a stock, which it leaves as it is.
- If the product already has a stock, the use case loads it and calls `registerAgain(productName)` on it:
  - With the same product name, it returns the stock unchanged, so nothing is stored or published.
  - With another product name, it is rejected with a `StockAlreadyRegisteredException`. Registering again never renames a stock.

## Consequences

- The quantity of a stock is always the sum of the changes of its confirmed adjustments.
- A product without units is told from a product without a stock.
- The factory alone does not protect a stock that already exists: its caller has to take it into account.
- A registration can be retried safely, also at the same time as the first one: the stock keeps its units, and no event is repeated.
- Whoever registers a product again with another name finds out, instead of having the name ignored.
- The name shown with the stock can differ from the current name of the product, until its event is processed.
- A product whose event has not been processed yet has no stock, so its units cannot be adjusted.

## Examples

### Good: A stock registered without units

```java
Result<Stock, StockEvent> registered = Stock.register(productId, productName, clock);   // quantity 0
```

### Good: A product registered again

```java
Optional<Stock> saved = stockRepository.saveIfAbsent(Stock.register(id, name, clock).value());
if (saved.isEmpty()) {
    return registerAgain(id, name);   // unchanged, or rejected with another name
}
```

### Good: The copy of the name updated

```java
Result<Stock, StockEvent> renamed = stock.rename(newProductName, clock);   // unchanged with the name it already has
```

### Bad: Looking for the stock before storing it

```java
if (stockQueryRepository.findById(id).isEmpty()) {
    stockRepository.save(Stock.register(id, name, clock).value());   // fails if another registration stored it in between
}
```

### Bad: Initial units given when the stock is registered

```java
Stock.register(productId, productName, Quantity.of(10), clock);   // 10 units that no adjustment explains
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/Stock.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/Stock.java): the `register` factory, and `registerAgain`.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/domain/product/ProductName.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/domain/product/ProductName.java): the copy of the name of the product.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/register/RegisterStockOnProductCreated.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/application/register/RegisterStockOnProductCreated.java): the use case, which registers the stock again if the product already has one.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/rename/RenameStockOnProductNameUpdated.java](../../../src/main/java/com/vromero/portfolio/inventory_service/stock/application/rename/RenameStockOnProductNameUpdated.java): the use case that updates the copy of the name.

## Related ADRs

- Overrides: [Root ADR-0031: Idempotent operations](../../../../docs/adrs/architecture/0031-idempotent-operations.md)
- Overrides: [Root ADR-0035: Repositories](../../../../docs/adrs/architecture/0035-repositories.md)
- [ADR-0001: Stock identified by its product](0001-stock-identified-by-its-product.md)
- [ADR-0003: Stock units changed by adjustments](0003-stock-units-changed-by-adjustments.md)
- [Root ADR-0113: Event processors](../../../../docs/adrs/infrastructure/messaging/0113-event-processors.md)
