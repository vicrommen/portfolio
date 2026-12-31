# ADR-0119: Contract tests

## Status

Accepted

## Context

A consumer declares its own record for each event it reads ([ADR-0114](../infrastructure/messaging/0114-consumed-event-payloads.md)), and the producer builds the payload in its mapper ([ADR-0081](../infrastructure/messaging/0081-outbox-event-mappers.md)). Each service tests its own side with messages written in its own tests ([ADR-0084](0084-published-event-tests.md), [ADR-0118](0118-consumed-event-tests.md)), so a member renamed by the producer, with its tests, breaks the consumer while every test of both services passes.

Testing both services together would find it, but needs both of them and their infrastructure running, and does not tell which change of the producer is safe.

## Decision

- Each event that a service consumes from another one has a contract, written with Pact. Contracts are consumer-driven: the consumer generates them and the producer verifies them.
- Contract tests have their own suite, `contractTest` ([ADR-0022](0022-separate-test-suites.md)), without Spring or containers.
- The consumer has one test per payload record, `<Event>PayloadContractTest`, in the package of the record:
  - It declares the message with the headers and members that this service reads, and no others, so the producer can change the rest freely.
  - The `eventType` is an exact value. The other headers and members are checked by their type or format, never by their value.
  - It reads the example message into the payload record, and checks every member of it.
  - The description of the message is `a <event type> event` (for example, `a product.created.v1 event`): the producer finds the message by it.
- A command has a contract too, made in the same way by the microservice that receives it, which is the consumer of the message (`<Command>PayloadContractTest`). Its headers are `id`, `commandType`, an exact value, and `replyTo`, and its description is `a <command type> command`.
- The producer has one test per aggregate, `<Aggregate>EventsContractTest`, in the package of its mappers. It verifies every contract in which the service is the provider, with a `@PactVerifyProvider` method per message, which translates an event emitted by the aggregate with its real mapper. It never writes the payload by hand.
- The answer that a service reads from the REST API of another one ([ADR-0121](../infrastructure/api/rest/0121-requests-to-other-microservices.md)) has a contract too, made in the same way: the consumer reads the example into its response record (`<Answer>ResponseContractTest`), and the producer builds it with its real assembler and the JSON types of its API, in the same test as its events. Only the answer is checked, without sending any request: the request is left to the end-to-end tests of each service.
- The names of the consumer and the provider are those of the services (for example, `inventory-service`).
- The usage statistics that Pact sends are disabled (`pact_do_not_track`).
- Where the contracts are stored and how they are kept up to date is defined in [ADR-0120](0120-versioned-contracts.md).

## Consequences

- A change of the producer that breaks a consumer fails in the tests of the producer, and names the consumer.
- The producer knows which members nobody reads, and can change them without a new version of the event ([ADR-0082](../infrastructure/messaging/0082-integration-event-types.md)).
- A message that a consumer adds to a contract fails in the producer until it has a method that builds it.
- The headers are built in the test of the producer as the outbox connector does ([ADR-0092](../infrastructure/messaging/debezium/0092-outbox-message-format.md)): a change in the configuration of the connector, or in the name of the topic, is not detected.
- A change in the path, the parameters or the limits of an endpoint that breaks a consumer is not detected.
- The key of a message is not part of its contract.
- Contracts check the shape of a message, not what the consumer does with it, which is left to its end-to-end tests.

## Examples

### Good: The consumer declares only what it reads

```java
.withMetadata(headers -> headers
        .add("eventType", "product.created.v1")
        .matchRegex("id", UUID_FORMAT, "b8eb2460-6c1f-4d0e-9a57-3f1f0c9b7a11"))
.withContent(LambdaDsl.newJsonBody(payload -> payload
        .uuid("productId", PRODUCT_ID)
        .stringType("name", "Running shoes")).build())
```

### Good: The producer translates a real event with its real mapper

```java
@PactVerifyProvider("a product.created.v1 event")
MessageAndMetadata productCreated() {
    Result<Product, ProductEvent> created = Product.create(...);
    return message(new ProductCreatedOutboxEventMapper(jsonMapper)
            .toOutboxEvent((ProductCreated) created.event().orElseThrow()));
}
```

### Bad: Members that the consumer does not read

```java
.stringType("description", "Light and comfortable")   // the producer could not change it, and nobody reads it
```

### Bad: The payload written by hand in the test of the producer

```java
return new MessageAndMetadata("{\"productId\": \"...\", \"name\": \"...\"}".getBytes(), headers);   // passes whatever the mapper does
```

## Real world examples

- [inventory-service/src/contractTest/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedPayloadContractTest.java](../../../inventory-service/src/contractTest/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedPayloadContractTest.java): the consumer, which generates the contract.
- [catalog-service/src/contractTest/java/com/vromero/portfolio/catalog_service/product/infrastructure/persistence/postgresql/ProductEventsContractTest.java](../../../catalog-service/src/contractTest/java/com/vromero/portfolio/catalog_service/product/infrastructure/persistence/postgresql/ProductEventsContractTest.java): the producer, which verifies it.
- [order-service/src/contractTest/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponseContractTest.java](../../../order-service/src/contractTest/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponseContractTest.java): the consumer of an answer of a REST API.

## Related ADRs

- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0081: Outbox event mappers](../infrastructure/messaging/0081-outbox-event-mappers.md)
- [ADR-0082: Integration event types](../infrastructure/messaging/0082-integration-event-types.md)
- [ADR-0084: Published event tests](0084-published-event-tests.md)
- [ADR-0092: Outbox message format](../infrastructure/messaging/debezium/0092-outbox-message-format.md)
- [ADR-0114: Consumed event payloads](../infrastructure/messaging/0114-consumed-event-payloads.md)
- [ADR-0118: Consumed event tests](0118-consumed-event-tests.md)
- [ADR-0120: Versioned contracts](0120-versioned-contracts.md)
