# ADR-0052: Test data isolation

## Status

Accepted

## Context

Integration and end-to-end tests share one database per test run ([ADR-0013](0013-shared-containers-for-integration-tests.md)), so the data of every test is visible to the others. A test that reads its own data by its identifiers is not affected. A test that searches, filters or counts cannot guarantee its result if the data of other tests is there.

Emptying the database after every test isolates them all, but it is paid by every test, including those that do not need it. Rolling back a transaction of the test does not work in end-to-end tests: the request runs in another thread of the server and commits its own transaction.

## Decision

- Tests do not clean their data: each one creates its own, with new identifiers, and reads only that.
- A test that needs an empty database, because it searches, filters or counts, empties it before it runs, in a `@BeforeEach` that calls `emptyTheDatabase()` of the base class of its suite.
- `emptyTheDatabase()` empties every table with `TRUNCATE ... CASCADE`, reading the tables from the catalog so that new tables are included, except the history of the migrations (`flyway_schema_history`).
- Tests never rely on rolling back a transaction to remove their data.

## Consequences

- Only the tests that need an empty database pay for emptying it.
- A search, filter or count finds only the data of its own test.
- Tests cannot run in parallel against the same database: emptying it would remove the data of another test.
- A new table needs no change in the tests.

## Examples

### Good: A search test that starts with an empty database

```java
class SearchOrdersEndToEndTest extends AbstractEndToEndTest {

    @BeforeEach
    void startWithAnEmptyDatabase() {
        emptyTheDatabase();
    }
}
```

### Bad: A count that depends on the data of other tests

```java
@Test
void findsThePendingOrders() {
    placeOrder();

    assertThat(searchPendingOrders().totalItems()).isEqualTo(1);   // fails when another test left pending orders
}
```

### Bad: A rollback expected to remove the data of an end-to-end test

```java
@Transactional   // the request commits in another thread: nothing is rolled back
class PlaceOrderEndToEndTest extends AbstractEndToEndTest {
}
```

## Real world examples

- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java): `emptyTheDatabase()` for the integration tests.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java): `emptyTheDatabase()` for the end-to-end tests.

## Related ADRs

- [ADR-0013: Shared containers for integration tests](0013-shared-containers-for-integration-tests.md)
- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
