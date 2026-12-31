# ADR-0125: Command processing

## Status

Accepted

## Context

A microservice asks another one for a change with a command, a message that names the use case to run and waits for a result (for example, `reserve-stock.v1`). An event tells a fact to whoever is interested, and nobody waits for an answer ([ADR-0113](../../infrastructure/messaging/0113-event-processors.md)). The answer of a command is part of its result: if the changes were stored without it, or it was sent without them, both services would disagree.

A command that breaks a business rule is not a failure. Retrying it does not help, and its issuer needs to know why it was rejected.

## Decision

- Commands and replies belong to the application layer. How they travel belongs to infrastructure ([ADR-0126](../../infrastructure/messaging/0126-command-bindings.md)).
- The shared kernel defines them in `application/command/`, in its `commands` feature, which a microservice that receives commands requires:
  - `Command<C>`: its id, its type, its key, where to reply (`replyTo`) and its payload.
  - `CommandProcessor<C>`: receives only the payload and calls one application service. It returns nothing.
  - `Reply`: `Succeeded`, without data, or `Rejected`, with the `code` and the message of the domain exception ([ADR-0026](../0026-domain-exceptions.md)).
  - `ReplyPublisher`: the port that stores the reply.
- `CommandExecutor` runs every command. In one transaction it registers the command in the inbox ([ADR-0111](../0111-transactional-inbox.md)), calls the processor and publishes the reply.
- A `BusinessRuleViolationException` or a `NotFoundException` rejects the command: its changes are rolled back, and another transaction registers it in the inbox and publishes the rejection.
- Any other exception, `InvalidValueException` included, reaches the caller with nothing stored and without a reply.
- The transactions of a command last at most 2 seconds. The limit is in `CommandExecutor`, since Spring ignores the one of a use case that joins an open transaction.
- Each command has its payload, `<Command>Command`, and its processor, `<Command>Processor`, in the folder of its use case. The processor is a `@Component`, not a `@Service`, so that it is not observed as another use case ([ADR-0099](../../infrastructure/observability/opentelemetry/0099-use-case-observations.md)).
- The use case knows nothing about commands: it receives scalars, like any other ([ADR-0043](0043-application-service-input-and-output.md)).

## Consequences

- A command never changes anything without a reply, nor replies without its changes.
- A rejected command counts as processed: if it is delivered again once it could succeed, it is discarded, since its issuer already knows that it was rejected.
- The same use case can be called from an API and by a command.
- The issuer of a command that fails, or that carries an invalid value, gets no reply.
- Commands and events are processed in different ways: an event has no class in the application layer, and its use case registers it in the inbox.

## Examples

### Good: A processor that only calls its use case

```java
@Component
public class ReserveStockProcessor implements CommandProcessor<ReserveStockCommand> {

    public void process(ReserveStockCommand command) {
        reserveStock.reserve(command.adjustmentId(), command.unitsByProduct());
    }
}
```

### Bad: A processor that decides the reply

```java
public void process(ReserveStockCommand command) {
    try {
        reserveStock.reserve(...);
    }
    catch (InsufficientStockException rejection) {
        replyPublisher.publish(...);   // repeated in every processor, and in a transaction that is rolled back
    }
}
```

### Bad: A use case that knows it runs because of a command

```java
@Transactional
public Adjustment reserve(UUID commandId, UUID adjustmentId, Map<UUID, Integer> unitsByProduct) {
    inbox.register(commandId, MessageType.COMMAND);   // CommandExecutor does it
```

## Real world examples

- [shared-kernel/src/commands/java/com/vromero/portfolio/shared_kernel/application/command/CommandExecutor.java](../../../../shared-kernel/src/commands/java/com/vromero/portfolio/shared_kernel/application/command/CommandExecutor.java): the transaction, the inbox and the reply of every command.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/application/reserve/ReserveStockProcessor.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/application/reserve/ReserveStockProcessor.java): a processor.
- [inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/adjustment/ReserveStockEndToEndTest.java](../../../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/adjustment/ReserveStockEndToEndTest.java): the replies, and the commands that are discarded.

## Related ADRs

- [ADR-0026: Domain exceptions](../0026-domain-exceptions.md)
- [ADR-0042: Application services](0042-application-services.md)
- [ADR-0044: Transactional application services](0044-transactional-application-services.md)
- [ADR-0111: Transactional inbox](../0111-transactional-inbox.md)
- [ADR-0126: Command bindings](../../infrastructure/messaging/0126-command-bindings.md)
