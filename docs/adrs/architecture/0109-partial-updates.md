# ADR-0109: Partial updates

## Status

Accepted

## Context

A client often changes one part of an aggregate and leaves the rest as it is, such as the price of a product. If the operation demands every part, the client has to send back data it does not want to change.

If a part that was left out is passed as `null`, the signature does not tell that it can be left out: a reader can take it as mandatory, or think that the `null` is stored. If the application service fills in the missing parts with the current ones, a rule of the domain, what an absent part means, ends up outside of it.

## Decision

- In an operation that changes only the parts it is given, every part that can be left out is an `Optional` parameter, both in the aggregate and in the application service. It is never a nullable parameter.
- An empty `Optional` keeps the current value of the part.
- The domain resolves the empty parts, not the application service, which only converts the given ones into value objects (`name.map(ProductName::of)`).
- The parts of a composite value object can be given on their own when changing only one of them makes sense, such as the amount or the currency of a price. They reach the aggregate as standard Java types, since a part has no rules without the others. The value object builds the new value from the given parts and its current ones, and validates it as any other.
- An operation that is given nothing, or only what the aggregate already has, returns `Result.unchanged(this)` ([ADR-0031](0031-idempotent-operations.md)).

## Consequences

- The signature tells which parts can be left out, and the compiler makes the callers decide what to pass.
- What an absent part means is decided and tested in one place, the domain.
- A part that is valid on its own can be rejected because of the current value of another: changing 12.50 EUR to JPY without a new amount fails, since the yen has no decimals.
- An empty `Optional` cannot express that a value is removed, only that it is kept.
- Signatures are longer, and callers wrap each part in an `Optional`.

## Examples

### Good: Optional parts, resolved by the domain

```java
public Result<Product, ProductEvent> update(Version expectedVersion, Optional<ProductName> newName,
        Optional<Description> newDescription, Optional<BigDecimal> newPriceAmount,
        Optional<Currency> newPriceCurrency, Clock clock) {
    // ...
    ProductName updatedName = newName.orElse(name);
    Price updatedPrice = price.with(newPriceAmount, newPriceCurrency);
    // ...
}
```

### Good: A composite value object completed with its current parts

```java
public Price with(Optional<BigDecimal> newAmount, Optional<Currency> newCurrency) {
    return of(newAmount.orElse(amount()), newCurrency.orElse(currency()));
}
```

### Bad: Nullable parameters

```java
/** A null name keeps the current one. */
public Product update(UUID productId, Long expectedVersion, String name, String description) { ... }
```

### Bad: Missing parts resolved by the application service

```java
ProductName newName = name.map(ProductName::of).orElse(product.name());   // a rule of the domain
product.update(version, newName, ...);
```

## Real world examples

- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/domain/Product.java](../../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/domain/Product.java): `update` keeps the current value of every empty part.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/domain/price/Price.java](../../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/domain/price/Price.java): `with` changes the amount, the currency or both, and validates the resulting price.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/application/update/UpdateProduct.java](../../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/application/update/UpdateProduct.java): an application service that converts the given parts and passes on the empty ones.

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0031: Idempotent operations](0031-idempotent-operations.md)
- [ADR-0036: Optimistic locking](0036-optimistic-locking.md)
- [ADR-0043: Application service input and output](application/0043-application-service-input-and-output.md)
- [ADR-0054: Missing values](0054-missing-values.md)
