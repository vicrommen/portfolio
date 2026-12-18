# ADR-0077: HQL criteria translators

## Status

Accepted

## Context

Read ports receive searches as a `ValidatedCriteria`, already accepted by the white list of the use case ([ADR-0062](../../architecture/application/0062-search-field-white-lists.md)): its fields are searchable and its values are converted. Each read adapter still has to turn it into a query, and doing it by hand in every adapter repeats the same code and invites values or names concatenated into the query. What changes from one search to another is only the entity, its alias and, sometimes, the attributes where the fields are stored, and that should be reviewed in one place.

## Decision

- Searches are translated to HQL by the shared kernel's abstract `HqlCriteriaTranslator` (`infrastructure/persistence/hql`). Each search of a read repository has its own subclass, next to its adapter, package-private and named `<Aggregate>HqlCriteriaTranslator` (for example, `OrderHqlCriteriaTranslator`).
- The subclass only declares, through the constructor of its parent:
  - The entity and its alias. The id of the entity is `<alias>.id`.
  - Optionally, a `Map<String, String>` from the name of a field, as the criteria names it, to the attribute of the entity it is stored in, relative to the alias (for example, `Map.of("createdAt", "creationMoment")`). A field that is not in the map is the attribute with its own name, `<alias>.<field>`.
- `translate(ValidatedCriteria)` is `final` and returns an `HqlQuery`: the query of the page, the query of the total, the parameters both bind, and the range of the page. The adapter runs both queries with the same parameters. It does not check the criteria again.
- The translation follows these rules:
  - Every value is bound as a parameter, never concatenated ([ADR-0038](0038-native-queries.md)).
  - Constants of enums are bound by their name, since entities store enums as text.
  - A filter on a field that ignores case compares `lower()` of the attribute with the value in lower case. Sorts never apply `lower()`.
  - `CONTAINS` searches the text anywhere, with its wildcards escaped. Its values must be text; otherwise the white list is wrongly declared, and the translation fails with an `IllegalStateException`.
  - Every filter must be met (AND), and the id, ascending, is always the last sort ([ADR-0063](0063-stable-search-order.md)).

## Consequences

- The translation of each search is reviewed in a single file, and no subclass can change how a criteria becomes HQL.
- Adapters do not build HQL for their searches, nor repeat the checks of the white list.
- A field without an attribute of the same name, and without a mapping, is only detected when the query runs, so every search is covered by integration tests against the real database ([ADR-0061](../../testing/0061-adapter-tests-against-real-infrastructure.md)).
- A field that ignores case is sorted with case.

## Examples

### Good: A translator whose entity has an attribute with the name of each field

```java
final class OrderHqlCriteriaTranslator extends HqlCriteriaTranslator {

    OrderHqlCriteriaTranslator() {
        super("OrderEntity", "o");
    }
}
```

### Good: A translator that maps the fields stored under another name

```java
final class InvoiceHqlCriteriaTranslator extends HqlCriteriaTranslator {

    InvoiceHqlCriteriaTranslator() {
        super("InvoiceEntity", "i", Map.of("createdAt", "creationMoment", "customerId", "customer.id"));
    }
}
```

### Bad: The adapter builds the HQL itself, with the name of the field concatenated

```java
String hql = "select o from OrderEntity o where o." + filter.field() + " = :value";
```

### Bad: The adapter checks the search again with a white list of its own

```java
public Page<Order> search(ValidatedCriteria criteria) {
    adapterWhiteList.requireFilterable(criteria);   // already done by the use case
    ...
}
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslator.java](../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslator.java): the generic translation, with bound parameters and the id as the last sort.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderHqlCriteriaTranslator.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderHqlCriteriaTranslator.java): the translator of the order search, without mappings.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepository.java): runs the page and the total with the same parameters.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslatorTest.java](../../../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslatorTest.java): the HQL produced for each operator, mapping and kind of value.

## Related ADRs

- [ADR-0038: Native queries](0038-native-queries.md)
- [ADR-0062: Search field white lists](../../architecture/application/0062-search-field-white-lists.md)
- [ADR-0063: Stable search order](0063-stable-search-order.md)
- [ADR-0039: Search criteria](../../architecture/0039-search-criteria.md)
- [ADR-0035: Repositories](../../architecture/0035-repositories.md)
- [ADR-0061: Adapter tests against real infrastructure](../../testing/0061-adapter-tests-against-real-infrastructure.md)
