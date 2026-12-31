# ADR-0126: Command bindings

## Status

Accepted

## Context

A microservice receives all its commands in one topic ([ADR-0086](kafka/0086-topic-naming.md)), and processes them in its application layer ([ADR-0125](../../architecture/application/0125-command-processing.md)). Infrastructure has to turn each message into its command, and to store the reply for Debezium to publish it.

The connector of a microservice publishes its outbox in order ([ADR-0091](debezium/0091-outbox-capture.md)). A message to a topic that does not exist is retried forever, and everything stored after it waits, the events of the microservice included, while the connector stays `RUNNING`. The topic of a reply is chosen by the issuer, so a wrong name in one command would stop everything that the receiver publishes.

## Decision

- The shared kernel has the listener of the commands, in its `commands` feature: a microservice declares none. It reads `<microservice>.commands`, once there is a binding.
- Each environment sets how many threads of an instance process commands, with `commands.concurrency` (`COMMANDS_CONCURRENCY`), 1 by default. It does not change the listeners of events.
- A message has a key, the headers `id`, `commandType` and `replyTo`, and its payload as JSON.
- Each version of a command has a `CommandBinding`: a Spring bean with its type, a literal with the version (`commandType()`), the class of its payload (`payloadType()`) and the `CommandProcessor` of the application (`processor()`). Two bindings of the same command stop the application from starting.
- The payload is a package-private record, `<Command>Payload`, that follows the rules of the consumed events ([ADR-0114](0114-consumed-event-payloads.md)). It implements `CommandPayload<C>`, whose `toCommand()` turns it into the payload of the application.
- The binding and the payload live in `infrastructure/messaging/kafka/command/<command>/v<version>/` of their domain.
- The topic in `replyTo` must exist: Kafka is asked before the command is processed, only once for each topic found.
- A message that cannot be read, that has no binding or whose topic for the reply does not exist is rejected with an `UnprocessableCommandException`: it is sent to the dead letter queue, never retried ([ADR-0116](kafka/0116-failed-events.md)), and gets no reply.
- The listener catches `MessageAlreadyProcessedException` and logs it at `DEBUG`: the command is consumed.
- The replies are stored in `outbox_replies`, a table of the `commands` feature, apart from the events. Its migration adds it to the publication of the outbox ([ADR-0080](../database/0080-outbox-table.md)).
- The type of a reply is the one of its command with the result before the version: `reserve-stock.succeeded.v1` or `reserve-stock.rejected.v1`. Its key is the one of the command.

## Consequences

- A new command is received by adding a package and its processor, without changing any class that exists.
- Commands of different partitions are processed at the same time, and those with the same key keep their order.
- The partitions of the topic are the limit: the threads of all the instances above that number stay idle. Each busy thread also uses a connection to the database.
- An unknown command is never ignored, unlike an unknown event: it was addressed to this microservice.
- An issuer with a wrong topic for its replies affects only its own commands.
- The topic of the replies of an issuer must be created before it sends its first command.
- A topic that is deleted after it was found is not detected, and stops the connector.
- The replies of the commands with the same key keep their order.

## Examples

### Good: A binding

```java
@Component
class ReserveStockBinding implements CommandBinding<ReserveStockPayload, ReserveStockCommand> {

    public String commandType() {
        return "reserve-stock.v1";
    }

    public Class<ReserveStockPayload> payloadType() {
        return ReserveStockPayload.class;
    }

    public CommandProcessor<ReserveStockCommand> processor() {
        return reserveStockProcessor;
    }
}
```

### Bad: A command processed without checking where to reply

```text
replyTo: ordr-service.replies   # the units are reserved, and no event of the microservice is published any more
```

### Bad: The command of the application read from the message

```java
jsonMapper.readValue(message.value(), ReserveStockCommand.class);   // the application changes with the contract
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/messaging/kafka/command/reservestock/v1/ReserveStockBinding.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/messaging/kafka/command/reservestock/v1/ReserveStockBinding.java): a binding.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/messaging/kafka/command/reservestock/v1/ReserveStockPayload.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/messaging/kafka/command/reservestock/v1/ReserveStockPayload.java): a payload, turned into its command.
- [shared-kernel/src/commands/java/com/vromero/portfolio/shared_kernel/infrastructure/messaging/kafka/command/CommandsListener.java](../../../../shared-kernel/src/commands/java/com/vromero/portfolio/shared_kernel/infrastructure/messaging/kafka/command/CommandsListener.java): the listener.
- [shared-kernel/src/commands/java/com/vromero/portfolio/shared_kernel/infrastructure/messaging/kafka/command/ReplyTopics.java](../../../../shared-kernel/src/commands/java/com/vromero/portfolio/shared_kernel/infrastructure/messaging/kafka/command/ReplyTopics.java): the topics of the replies.

## Related ADRs

- [ADR-0080: Outbox table](../database/0080-outbox-table.md)
- [ADR-0091: Outbox capture](debezium/0091-outbox-capture.md)
- [ADR-0092: Outbox message format](debezium/0092-outbox-message-format.md)
- [ADR-0113: Event processors](0113-event-processors.md)
- [ADR-0114: Consumed event payloads](0114-consumed-event-payloads.md)
- [ADR-0125: Command processing](../../architecture/application/0125-command-processing.md)
