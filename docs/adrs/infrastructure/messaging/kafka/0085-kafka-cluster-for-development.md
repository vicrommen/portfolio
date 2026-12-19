# ADR-0085: Kafka cluster for development

## Status

Accepted

## Context

The microservices publish their integration events to Kafka ([ADR-0078](../../../architecture/0078-transactional-outbox.md)). A single broker in the development environment hides problems that only appear with replication: a topic with a replication factor that the cluster cannot honour, or a write that waits for replicas. A topic created by accident, because a producer or a consumer asked for a name that does not exist, gets the defaults of the cluster without anyone noticing.

## Decision

- The Compose development environment ([ADR-0009](../../docker/0009-root-compose-development-environment.md)) runs a Kafka cluster of three nodes, `kafka-1` to `kafka-3`, in KRaft mode, each one both broker and controller, with the `apache/kafka` image ([ADR-0010](../../docker/0010-pinned-container-image-versions.md)).
- The settings shared by the nodes are written once, in a YAML anchor (`x-kafka-environment`):
  - `num.partitions` 3, `default.replication.factor` 3 and `min.insync.replicas` 2, so a write acknowledged by every in-sync replica survives the loss of one node.
  - `auto.create.topics.enable` false: topics are only created explicitly ([ADR-0087](0087-topic-declarations.md)).
  - The internal topics of Kafka (consumer offsets, transactions, share groups) also have a replication factor of 3 and a minimum of 2 in-sync replicas: their defaults ignore the settings above.
- Each node has three listeners:
  - `CONTROLLER` (`:9093`): the KRaft quorum, never advertised.
  - `INTERNAL` (`kafka-N:9092`): between brokers and for the services of the Compose network.
  - `EXTERNAL` (`localhost:N9092`): for tools on the host, on a different port per node.
- Each node has a healthcheck (`kafka-broker-api-versions.sh`), so other services wait for the cluster with `service_healthy`.
- The cluster id is written in `compose.yaml`: it is not a credential.

## Consequences

- Replication and in-sync replicas behave in development as in a real cluster.
- A topic that is not declared does not exist: producing to it fails with `UNKNOWN_TOPIC_OR_PARTITION`.
- Clients inside the network and on the host reach the leader of each partition, because each listener advertises an address they can resolve.
- Three JVMs use more memory than a single broker.
- Data is kept in the containers: a recreated node loses it, and the init services create the topics again.

## Examples

### Good: Shared settings in an anchor, one listener per kind of client

```yaml
x-kafka-environment: &kafka-environment
  KAFKA_PROCESS_ROLES: 'broker,controller'
  KAFKA_AUTO_CREATE_TOPICS_ENABLE: 'false'
  KAFKA_MIN_INSYNC_REPLICAS: '2'

services:
  kafka-1:
    environment:
      <<: *kafka-environment
      KAFKA_NODE_ID: '1'
      KAFKA_ADVERTISED_LISTENERS: 'INTERNAL://kafka-1:9092,EXTERNAL://localhost:19092'
```

### Bad: A single listener advertised to every client

```yaml
      KAFKA_ADVERTISED_LISTENERS: 'PLAINTEXT://kafka-1:9092'   # the host cannot resolve kafka-1
```

### Bad: Topics created on demand

```yaml
      KAFKA_AUTO_CREATE_TOPICS_ENABLE: 'true'   # a misspelled name becomes a new topic
```

## Real world examples

- [compose.yaml](../../../../../compose.yaml): the anchor and the three nodes.

## Related ADRs

- [ADR-0009: Root Compose development environment](../../docker/0009-root-compose-development-environment.md)
- [ADR-0010: Pinned container image versions](../../docker/0010-pinned-container-image-versions.md)
- [ADR-0087: Topic declarations](0087-topic-declarations.md)
- [ADR-0088: Kafka Connect cluster](0088-kafka-connect-cluster.md)
