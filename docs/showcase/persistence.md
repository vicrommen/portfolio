# Persistence

How aggregates are stored and searched: PostgreSQL behind the repository ports, a schema owned by migrations, version checks on every write, locks on contended rows, and searches limited to a white list.

## PostgreSQL with Spring Data JPA

### Overview

Each microservice owns its database. The domain only knows two ports per aggregate, one to write and one to read, and the PostgreSQL adapters implement them with Spring Data JPA. JPA entities and Spring Data repositories never leave the adapter package, so the domain stays free of persistence details.

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderRepository.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderRepository.java): write port.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderQueryRepository.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/OrderQueryRepository.java): read port.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql): adapters, entity, mapper and Spring Data repository.
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/PersistenceArchRules.java](../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/PersistenceArchRules.java): the rule that keeps Spring Data repositories inside their adapter package.

### How it is used

- Ports and adapters: `OrderRepository` (`save`) and `OrderQueryRepository` (`findById`, `search`) live in the domain; `PostgreSqlOrderRepository` and `PostgreSqlOrderQueryRepository` implement them in `infrastructure/persistence/postgresql`.
- Mapper: `OrderMapper` turns the aggregate into an `OrderEntity` and back. Rebuilding an order goes through its constructor, so a row that breaks an invariant fails when it is read instead of spreading.
- Lines as JSON: the order lines are value objects that are always loaded with their order, so they are stored as a `JSONB` column of the order row instead of a child table.
- Package-private Spring Data: `OrderJpaRepository` and the adapters are package-private. An ArchUnit rule fails the build if a Spring Data repository is public or lives outside `infrastructure.persistence`, so no other layer can skip the ports, the mapper or the version check.
- Every adapter is covered by integration tests against a real PostgreSQL container (Testcontainers).

### How to verify

1. Run the repository integration tests, with Docker running:

   ```bash
   cd order-service
   ./gradlew integrationTest --tests '*PostgreSqlOrder*'
   ```

   Expected: `BUILD SUCCESSFUL`. The report in `build/reports/tests/integrationTest/index.html` lists the scenarios of `PostgreSqlOrderRepositoryIntegrationTest` (save, version conflicts) and `PostgreSqlOrderQueryRepositoryIntegrationTest` (find by id, search).

2. Make the Spring Data repository public and watch the architecture tests fail:

   ```bash
   sed -i 's/^interface OrderJpaRepository/public interface OrderJpaRepository/' \
       src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderJpaRepository.java
   ./gradlew architectureTest
   ```

   Expected: `BUILD FAILED`, with `PersistenceArchTest > ... > springDataRepositoriesAreOnlyVisibleInTheirAdapterPackage FAILED`. Undo the change with `git checkout -- src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderJpaRepository.java`.

## Schema migrations with Flyway

### Overview

The database schema is created and changed only by versioned Flyway migrations, which run when the service starts. Hibernate never changes the schema: it only checks that the entities match it, so a missing migration stops the service at startup instead of failing at runtime.

### Where it is used

- [order-service/src/main/resources/db/migration/](../../order-service/src/main/resources/db/migration): migrations.
- [catalog-service/src/main/resources/db/migration/V20261227_0953__create_products.sql](../../catalog-service/src/main/resources/db/migration/V20261227_0953__create_products.sql): the indexes of the searches of products by name, description, price and status.
- [shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/](../../shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events): a migration of the shared kernel, for the table of the [transactional outbox](distributed-systems.md#transactional-outbox).
- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml): the locations of the migrations, `ddl-auto: validate` and `out-of-order: false`.

### How it is used

- Naming: migrations are named after the moment they were created, in UTC: `V<yyyyMMdd_HHmm>__<description>.sql` (for example, `V20261206_1340__create_orders.sql`, version `20261206.1340`), so versions sort by date and time.
- Order: `out-of-order: false` rejects a migration older than the last applied one, so the schema history is the same in every environment.
- Migrations of the shared kernel: a feature of the shared kernel that needs a table ships its migration in `db/shared-kernel/<feature>`, never in `db/migration`, so a microservice only gets the table when it lists that folder in `spring.flyway.locations`, next to its own. Its migrations are applied and recorded in the history of the microservice, in version order with its own.
- Validation: `spring.jpa.hibernate.ddl-auto: validate` makes Hibernate check the entities against the migrated schema at startup.
- Indexes follow the queries: the orders of a customer by creation date, with the id as the last sort criterion, are served by `orders_customer_id_created_at_idx`.
- Searches for a text inside the name or the description of a product, ignoring case (`lower(name) like '%shoes%'`), are served in catalog-service by trigram indexes (`pg_trgm`, `products_lower_name_trgm_idx` and `products_lower_description_trgm_idx`), since a B-tree cannot find a text in the middle of a value. They help from three characters on: a shorter text has no trigram to look for.

### How to verify

1. Start the whole system from the repository root:

   ```bash
   cp .env.example .env   # first time only
   docker compose up -d --build --wait
   ```

   Expected: `order-service-db` and `order-service` end `Healthy`.

2. List the migrations Flyway applied:

   ```bash
   docker compose exec order-service-db sh -c \
       'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "select version, description, success from flyway_schema_history"'
   ```

   Expected: one row per migration, all with `success` as `t`. Among them, `20261206.1340 | create orders | t`, a migration of the microservice, and `20261218.1040 | create outbox events | t`, a migration of the outbox from the shared kernel.

3. Look at the table and its indexes:

   ```bash
   docker compose exec order-service-db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "\d orders"'
   ```

   Expected: the `orders` table with `lines` as `jsonb`, `version` as `bigint`, and the indexes `orders_pkey` and `orders_customer_id_created_at_idx`. Stop everything with `docker compose down`.

## Optimistic locking

### Overview

Every aggregate carries a version. A change is only saved if the stored version is still the one the change was based on, so two operations that change the same order at the same time cannot overwrite each other: the second one is rejected.

### Where it is used

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Version.java](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/Version.java): the version every aggregate carries.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepository.java): write adapter.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepositoryIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepositoryIntegrationTest.java): conflict scenarios.

### How it is used

- The version is part of the aggregate, not only of the entity: a new order has none, an operation that a client requests carries the version the client read (so a change based on an outdated read is rejected, even if the use case loaded the current order), and any other operation keeps the version it was read with.
- The entity maps it with JPA `@Version`. The adapter saves with `saveAndFlush`, so the version check runs inside `save`, and returns the order with its new version.
- A stale version, or an order that is not stored, is rejected by Hibernate as a version conflict; a new order whose id is already stored is rejected by the primary key.

### How to verify

1. Run the write repository tests, with Docker running:

   ```bash
   cd order-service
   ./gradlew integrationTest --tests '*PostgreSqlOrderRepositoryIntegrationTest'
   ```

   Expected: `BUILD SUCCESSFUL`. The report lists, among others, `rejectsAnOrderChangedByAnotherOperation` (a change based on an old version is rejected) and `savesAChangeAndReturnsTheNewVersion`.

## Pessimistic locking

### Overview

Every adjustment of a product changes the same row, its stock. With optimistic locking alone, most of the simultaneous adjustments of a popular product would be rejected, although they are compatible: "3 units leave" is as valid after another adjustment as before it, while there are units left. So an adjustment locks the rows of its stocks when it loads them, and simultaneous ones wait for each other instead of failing.

### Where it is used

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/StockJpaRepository.java](../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/StockJpaRepository.java): the query with `PESSIMISTIC_WRITE`.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/application/adjust/AdjustStocks.java](../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/application/adjust/AdjustStocks.java): the use case that locks the stocks, in a transaction with a time limit.
- [inventory-service/src/integrationTest/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockQueryRepositoryIntegrationTest.java](../../inventory-service/src/integrationTest/java/com/vromero/portfolio/inventory_service/stock/infrastructure/persistence/postgresql/PostgreSqlStockQueryRepositoryIntegrationTest.java): only the stocks found are locked.
- [inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/adjustment/AdjustStocksEndToEndTest.java](../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/adjustment/AdjustStocksEndToEndTest.java): simultaneous adjustments, and a stock that stays locked.

### How it is used

- Without deadlocks between adjustments: the stocks of an operation are locked in a single query sorted by product, whatever the order of the request, so two operations on the same products lock them in the same order.
- Without overselling: the units are checked once the stock is locked, so each adjustment sees the quantity left by the previous one.
- With a limit: the transaction lasts at most 2 seconds, including the wait. A longer one is rolled back and answered with `503`, so a transaction that hangs does not take every connection of the service.

### How to verify

1. Run the tests, with Docker running:

   ```bash
   cd inventory-service
   ./gradlew integrationTest --tests '*PostgreSqlStockQueryRepositoryIntegrationTest' endToEndTest --tests '*AdjustStocksEndToEndTest'
   ```

   Expected: `BUILD SUCCESSFUL`. The reports list, among others, `locksOnlyTheStocksFoundToUpdate`, `appliesEveryOperationSentAtTheSameTime` and `answersThatItCanBeRetriedWhenTheStockStaysLocked`.

2. With the product and the `adjust` command of [Idempotent requests](rest-api.md#idempotent-requests), and from the repository root, lock its stock for 5 seconds from another session and adjust it meanwhile:

   ```bash
   docker compose exec -T inventory-service-db psql -U "$INVENTORY_SERVICE_DB_USER" -d inventory_service \
     -c BEGIN -c "SELECT quantity FROM stocks WHERE product_id = '$PRODUCT' FOR UPDATE" -c 'SELECT pg_sleep(5)' -c COMMIT > /dev/null &
   sleep 1
   KEY=$(cat /proc/sys/kernel/random/uuid)
   adjust $KEY 1
   wait
   adjust $KEY 1
   ```

   Expected: `503` with `"code":"server.timeout"` after 2 seconds, and then `200` with one more unit: the same request, with the same key, is applied once the stock is free.

## Search criteria

### Overview

Aggregates are listed with filters, sorts and pages through a single `search` method per read port, instead of one query method per combination of filters. The search is described with framework-free types of the shared kernel. Each use case declares in a white list which fields can be searched and validates the search before calling the read port, which only accepts a validated search: field names sent by a client never reach the query, whatever the database. Each read adapter then translates it into a query with bound parameters.

### Where it is used

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria/](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/criteria): `Criteria`, `Filter`, `FilterOperator`, `Sort`, `Page`, the white list (`SearchableFields`, `SearchableField`, `ValueParser`), the validated search (`ValidatedCriteria`, `ValidatedFilter`) and their exceptions.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrdersWhiteList.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrdersWhiteList.java): the searchable fields of the order search, applied by [SearchOrders](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java).
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/search/SearchStocksWhiteList.java](../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/search/SearchStocksWhiteList.java): the searchable fields of the stock search, with a text that ignores case and an integer.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/application/search/SearchProductsWhiteList.java](../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/application/search/SearchProductsWhiteList.java): the searchable fields of the product search, with a price as two fields, its amount and its currency.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslator.java](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslator.java): the translation of a validated search into HQL, extended by [OrderHqlCriteriaTranslator](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderHqlCriteriaTranslator.java) for the orders.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepositoryIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepositoryIntegrationTest.java): search scenarios against PostgreSQL.

### How it is used

- A `Criteria` holds filters (all of them must be met), sorts, a page (from 0) and a size (1 to 100). Operators: `EQ`, `NE`, `GT`, `GTE`, `LT`, `LTE`, `CONTAINS`, `IN`, `NIN` (at most 100 values) and `BETWEEN`.
- The white list of a use case declares, per field, its public name, a `ValueParser`, the operators it supports, whether it can be sorted by and whether text ignores case. The parser reads the text of a value and validates it with the value object of the domain: for example, `ValueParser.uuid(CustomerId::of)` reads a UUID and validates it as a customer id. An amount is two fields, read by `ValueParser.decimal()` and `ValueParser.currency()`. Invalid values fail with domain codes such as `value.invalid-uuid`, `value.invalid-integer` or `value.unknown`.
- The use case calls `criteria.validate(whiteList)`. A field or operator outside the white list is rejected with an error code (`criteria.filter.field-unknown`, `criteria.filter.operator-unsupported`, `criteria.sort.field-unsupported`), and every rejection of a filter is reported with the field and operator of that filter (`InvalidFilterException`), keeping its code, so it tells which filter was rejected. Otherwise it returns a `ValidatedCriteria`, with the values converted, which only `validate` can create and is the only search the read port accepts.
- `OrderHqlCriteriaTranslator` declares the entity and its alias (and, when a field is stored under another name, the attribute it maps to); the shared kernel translates the search into HQL with bound parameters: every value is a parameter, never concatenated, enum constants are bound by name, `CONTAINS` escapes its wildcards, and the id is always the last sort, so pages neither repeat nor skip items. The adapter runs the page and the total with the same parameters.

### How to verify

1. Run the unit tests of the search types, the white list and the translator:

   ```bash
   cd shared-kernel
   ./gradlew test --tests '*.domain.criteria.*' --tests '*.hql.*'
   ```

   Expected: `BUILD SUCCESSFUL`, even with Docker stopped. The report in `build/reports/tests/test/index.html` shows the rejections of the white list in `SearchableFieldsTest`, each one reported in its filter, the conversion of each kind of value in `ValueParserTest`, and the HQL produced for each operator and field name mapping in `HqlCriteriaTranslatorTest`.

2. Run the unit tests of the white list of the order search:

   ```bash
   cd ../order-service
   ./gradlew test --tests '*SearchOrdersWhiteListTest'
   ```

   Expected: `BUILD SUCCESSFUL`, even with Docker stopped. The report lists the fields it accepts with their converted values (`acceptsACustomerIdAsItsUuid`, `acceptsAStatusAsItsConstant`, `acceptsACreationRangeAsInstants`) and what it rejects (`rejectsAPartOfTheOrderThatIsNotSearchable`, `rejectsSortingByTheStatus`, a customer id that is not version 4, an unsupported operator).

3. Run the search against PostgreSQL, with Docker running:

   ```bash
   ./gradlew integrationTest --tests '*PostgreSqlOrderQueryRepositoryIntegrationTest'
   ```

   Expected: `BUILD SUCCESSFUL`. The report lists the filters by customer, status and creation moment, the sorted pages with their total, and the tie broken by id.

## Related ADRs

- [ADR-0007: Database per microservice](../adrs/architecture/0007-database-per-microservice.md)
- [ADR-0035: Repositories](../adrs/architecture/0035-repositories.md)
- [ADR-0036: Optimistic locking](../adrs/architecture/0036-optimistic-locking.md)
- [inventory-service ADR-0006: Pessimistic locking of stock adjustments](../../inventory-service/docs/adrs/architecture/0006-pessimistic-locking-of-stock-adjustments.md)
- [ADR-0039: Search criteria](../adrs/architecture/0039-search-criteria.md)
- [ADR-0040: Instant precision](../adrs/architecture/0040-instant-precision.md)
- [ADR-0033: Schema migrations with Flyway](../adrs/infrastructure/database/0033-schema-migrations-with-flyway.md)
- [ADR-0034: Migration naming](../adrs/infrastructure/database/0034-migration-naming.md)
- [ADR-0037: Persistence mappers](../adrs/infrastructure/database/0037-persistence-mappers.md)
- [ADR-0038: Native queries](../adrs/infrastructure/database/0038-native-queries.md)
- [ADR-0041: Spring Data repositories](../adrs/infrastructure/database/0041-spring-data-repositories.md)
- [ADR-0062: Search field white lists](../adrs/architecture/application/0062-search-field-white-lists.md)
- [ADR-0063: Stable search order](../adrs/infrastructure/database/0063-stable-search-order.md)
- [ADR-0066: Database naming](../adrs/infrastructure/database/0066-database-naming.md)
- [ADR-0077: HQL criteria translators](../adrs/infrastructure/database/0077-hql-criteria-translators.md)
- [ADR-0079: Shared kernel migrations](../adrs/infrastructure/database/0079-shared-kernel-migrations.md)
- [ADR-0110: Search indexes](../adrs/infrastructure/database/0110-search-indexes.md)
