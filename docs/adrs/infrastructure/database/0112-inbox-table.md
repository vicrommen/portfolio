# ADR-0112: Inbox table

## Status

Accepted

## Context

A microservice registers the messages it has processed in an inbox, in the same transaction as their changes, and a repeated one is rejected ([ADR-0111](../../architecture/0111-transactional-inbox.md)). Every microservice that processes messages needs the same table and adapter. Two copies of a message can also be processed at the same time: if the adapter looked for the message before storing it, neither would find it. And if it relied on the error of the primary key, it would have to tell that error from any other failure of the database.

## Decision

- The inbox lives in the `inbox` feature of the shared kernel (`src/inbox`), published as its own variant like the `outbox-events` feature ([ADR-0080](0080-outbox-table.md)). A microservice that processes messages requires the feature and includes its migration, `classpath:db/shared-kernel/inbox` ([ADR-0079](0079-shared-kernel-migrations.md)).
- The table is `inbox_messages`: `id` (UUID), `type` (the name of the constant of `MessageType`) and `processed_at`. Its primary key is `(id, type)`. Rows are only inserted, never updated or deleted: no version, no other index.
- The adapter stores each message with a single `INSERT ... ON CONFLICT DO NOTHING`, a native query ([ADR-0038](0038-native-queries.md)). No row inserted means that the message was already processed.
- `processed_at` is read from the `Clock` of the microservice ([ADR-0032](../../architecture/0032-time-in-the-domain.md)), never from the database.
- `InboxMessageEntity`, `InboxMessageJpaRepository` and `PostgreSqlInbox`, the adapter of `Inbox`, are package-private ([ADR-0041](0041-spring-data-repositories.md)).
- `InboxAutoConfiguration` registers the package of the inbox for JPA entities and Spring Data repositories (`@AutoConfigurationPackage`) and creates the `Inbox` bean, unless the microservice declares its own ([ADR-0057](../../architecture/0057-shared-spring-boot-configuration.md)).
- JPA and Spring Data are compile-only dependencies of the feature: the microservices that require it already have them.

## Consequences

- A microservice gets the inbox with one dependency and one Flyway location.
- Of two copies processed at the same time, the second one waits for the transaction of the first: it is rejected if the first is committed, and processed if it is rolled back.
- A repeated message is detected when it is registered, not when the transaction is committed.
- While a message is being processed, a copy of it keeps a connection waiting.
- Renaming a constant of `MessageType` requires migrating the stored rows.
- A microservice without a `Clock` bean, which the `spring` feature provides, does not start with the inbox.

## Examples

### Good: A microservice requires the feature and includes its migration

```groovy
implementation(libs.shared.kernel) {
    capabilities {
        requireFeature('inbox')
    }
}
```

```yaml
spring:
  flyway:
    locations: classpath:db/migration,classpath:db/shared-kernel/inbox
```

### Good: The message stored unless it already is

```sql
insert into inbox_messages (id, type, processed_at)
values (:id, :type, :processedAt)
on conflict (id, type) do nothing
```

### Bad: Looking for the message before storing it

```java
if (inboxMessageJpaRepository.existsById(id)) {   // two copies at the same time: neither finds the other
    throw new MessageAlreadyProcessedException(messageId, type);
}
inboxMessageJpaRepository.save(message);
```

### Bad: The repeated message detected by the error of the primary key

```java
inboxMessageJpaRepository.save(message);   // inserted when the transaction ends, after all the work is done,
                                           // and rejected with the error of any broken constraint
```

## Real world examples

- [shared-kernel/src/inbox/resources/db/shared-kernel/inbox/V20261228_0705__create_inbox_messages.sql](../../../../shared-kernel/src/inbox/resources/db/shared-kernel/inbox/V20261228_0705__create_inbox_messages.sql): the table.
- [shared-kernel/src/inbox/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/InboxMessageJpaRepository.java](../../../../shared-kernel/src/inbox/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/InboxMessageJpaRepository.java): the native insertion.
- [shared-kernel/src/inbox/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/InboxAutoConfiguration.java](../../../../shared-kernel/src/inbox/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/InboxAutoConfiguration.java): the registration of the package and the bean.
- [shared-kernel/build.gradle](../../../../shared-kernel/build.gradle): the feature and its compile-only dependencies.

## Related ADRs

- [ADR-0032: Time in the domain](../../architecture/0032-time-in-the-domain.md)
- [ADR-0038: Native queries](0038-native-queries.md)
- [ADR-0041: Spring Data repositories](0041-spring-data-repositories.md)
- [ADR-0057: Shared Spring Boot configuration](../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0079: Shared kernel migrations](0079-shared-kernel-migrations.md)
- [ADR-0080: Outbox table](0080-outbox-table.md)
- [ADR-0111: Transactional inbox](../../architecture/0111-transactional-inbox.md)
