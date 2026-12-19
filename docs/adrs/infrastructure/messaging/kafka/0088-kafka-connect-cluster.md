# ADR-0088: Kafka Connect cluster

## Status

Accepted

## Context

Debezium publishes the outbox of each microservice ([ADR-0078](../../../architecture/0078-transactional-outbox.md)). It can run inside the microservice (embedded), as a standalone server (Debezium Server), or as connectors of Kafka Connect. Running it inside the microservice ties the publication to the life of the application, which the outbox is meant to avoid, and a standalone process per microservice multiplies the processes to operate.

## Decision

- Debezium runs as connectors of a single Kafka Connect cluster, in distributed mode, shared by every microservice: each microservice adds its connectors ([ADR-0089](0089-connector-declarations.md)), not its own Connect.
- In the development environment, the cluster is the service `kafka-connect`, with the `quay.io/debezium/connect` image (Kafka Connect with the Debezium connectors installed) and one worker.
- The worker:
  - joins the cluster `GROUP_ID=kafka-connect`, which other workers join to share its tasks;
  - stores its state in `kafka-connect.configs`, `kafka-connect.offsets` and `kafka-connect.status`, with a replication factor of 3, and creates them itself, compacted, with the partitions it requires;
  - exposes its REST API on `localhost:8083`, with `GET /health` as healthcheck;
  - starts once the brokers are healthy and the topics are declared (`kafka-topics-init` completed), so its connectors never publish to a missing topic.

## Consequences

- Publishing the outbox does not depend on the microservices running.
- Connectors survive restarts: their configurations and positions are stored in Kafka.
- A new microservice only adds connectors, not infrastructure.
- Every connector shares the resources of the same workers, and a worker that fails stops its tasks until another worker takes them.

## Examples

### Good: One Connect cluster that runs the connectors of every microservice

```yaml
  kafka-connect:
    image: 'quay.io/debezium/connect:3.8'
    environment:
      - 'GROUP_ID=kafka-connect'
      - 'CONFIG_STORAGE_TOPIC=kafka-connect.configs'
      - 'CONNECT_CONFIG_STORAGE_REPLICATION_FACTOR=3'
```

### Bad: Debezium embedded in the microservice

```java
DebeziumEngine<ChangeEvent<String, String>> engine = DebeziumEngine.create(Json.class)...;   // stops with the application
```

### Bad: A Connect per microservice

```yaml
  order-service-connect:
    image: 'quay.io/debezium/connect:3.8'
  payment-service-connect:
    image: 'quay.io/debezium/connect:3.8'   # one more cluster to operate for each microservice
```

## Real world examples

- [compose.yaml](../../../../../compose.yaml): the service `kafka-connect`.

## Related ADRs

- [ADR-0078: Transactional outbox](../../../architecture/0078-transactional-outbox.md)
- [ADR-0085: Kafka cluster for development](0085-kafka-cluster-for-development.md)
- [ADR-0089: Connector declarations](0089-connector-declarations.md)
- [ADR-0090: Credentials in connector configurations](0090-credentials-in-connector-configurations.md)
