# ADR-0087: Topic declarations

## Status

Accepted

## Context

The Kafka cluster of development does not create topics on demand ([ADR-0085](0085-kafka-cluster-for-development.md)), so every topic must be created explicitly. The topics of a microservice change with its code, and belong to it like its migrations. Their names follow [ADR-0086](0086-topic-naming.md).

## Decision

- Each microservice declares the topics named after it ([ADR-0086](0086-topic-naming.md)): those of its events, its commands and its replies, and its dead letter queues ([ADR-0117](0117-dead-letter-queues.md)). They live in `<microservice>/kafka/topics/`, one properties file per topic, named after the topic (`<topic>.properties`):
  - `partitions` and `replication.factor`, required: the shape of the topic.
  - Any other key is a topic configuration (for example, `cleanup.policy` or `retention.ms`).
  - The topics of other microservices are not declared here, even if it publishes to them or reads them: events are declared by who publishes them, and commands and replies by who reads them.
  - Every value is written, even when it matches the defaults of the cluster.
- The declarations are sized for the cluster of the development environment ([ADR-0085](0085-kafka-cluster-for-development.md)).
- `kafka/create-topics.sh` applies them, from the one-shot service `kafka-topics-init` ([ADR-0009](../../docker/0009-root-compose-development-environment.md)), which mounts the folder of each microservice:
  - A missing topic is created with its values.
  - An existing topic gets the configurations of its file; configurations removed from the file are kept.
  - A topic whose partitions or replication factor differ from its file fails the script: changing partitions moves keys to other partitions and breaks the order of the events of an aggregate, so it is never done implicitly.
- The internal topics of Kafka Connect are not declared: Connect creates them with the configuration it requires ([ADR-0088](0088-kafka-connect-cluster.md)).

## Consequences

- A microservice changes its topics in the same change as the code that needs them.
- `docker compose up` fails at `kafka-topics-init` when a declaration is wrong or no longer matches its topic.
- Changing the partitions of a topic in development requires recreating the environment (`docker compose down`).

## Examples

### Good: A declaration with its shape and its configurations

```properties
# order-service/kafka/topics/order-service.order.events.properties
partitions=3
replication.factor=3

cleanup.policy=delete
retention.ms=604800000
min.insync.replicas=2
```

### Bad: Topics declared in one central file

```text
kafka/topics.yaml   # every microservice edits it, apart from the code that publishes to its topics
```

### Bad: The microservice creates its topics at startup

```java
@Bean
NewTopic orderEvents() {   // the application needs admin rights, and the producer is Debezium, not the application
    return TopicBuilder.name("order-service.order.events").partitions(3).build();
}
```

## Real world examples

- [order-service/kafka/topics/order-service.order.events.properties](../../../../../order-service/kafka/topics/order-service.order.events.properties): a topic of events.
- [inventory-service/kafka/topics/inventory-service.catalog-service.product.events.dlq.properties](../../../../../inventory-service/kafka/topics/inventory-service.catalog-service.product.events.dlq.properties): a dead letter queue, declared by its consumer.
- [orchestration-service/kafka/topics/orchestration-service.replies.properties](../../../../../orchestration-service/kafka/topics/orchestration-service.replies.properties): the replies, declared by the microservice that reads them.
- [kafka/create-topics.sh](../../../../../kafka/create-topics.sh): the script that applies the declarations.
- [compose.yaml](../../../../../compose.yaml): the service `kafka-topics-init`, with the folder of each microservice.

## Related ADRs

- [ADR-0009: Root Compose development environment](../../docker/0009-root-compose-development-environment.md)
- [ADR-0085: Kafka cluster for development](0085-kafka-cluster-for-development.md)
- [ADR-0086: Topic naming](0086-topic-naming.md)
- [ADR-0088: Kafka Connect cluster](0088-kafka-connect-cluster.md)
- [ADR-0117: Dead letter queues](0117-dead-letter-queues.md)
