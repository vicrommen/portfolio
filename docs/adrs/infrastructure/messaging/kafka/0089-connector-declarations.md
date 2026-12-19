# ADR-0089: Connector declarations

## Status

Accepted

## Context

A connector of Kafka Connect in distributed mode is not configured in the container of the worker: it is registered through the REST API, and the cluster stores its configuration in Kafka ([ADR-0088](0088-kafka-connect-cluster.md)). Registering it by hand is not reproducible, and a connector can be accepted and then fail (for example, with a wrong password) while nothing waits for it.

## Decision

- Each microservice declares its connectors in `<microservice>/debezium/`, one JSON file per connector, named after it (`<connector>.json`), with the configuration as `PUT /connectors/<connector>/config` receives it.
- `kafka/register-connectors.sh` registers them, from the one-shot service `kafka-connect-init` ([ADR-0009](../../docker/0009-root-compose-development-environment.md)), which mounts the folder of each microservice:
  - `PUT /connectors/<connector>/config` creates a missing connector and applies the file to an existing one.
  - Each connector and all its tasks must reach `RUNNING` before a timeout; a connector that fails, fails the script with its error.
- `kafka-connect-init` starts once Kafka Connect is healthy and the microservices whose connectors it registers are healthy, so the database objects that their migrations create (for example, a publication) exist.

## Consequences

- A connector changes in the same change as the microservice it publishes.
- `docker compose up` fails at `kafka-connect-init` when a connector cannot start.
- `RUNNING` does not prove that events are published: a connector can run and wait, for example, for a missing topic. Only reading the topic proves it.

## Examples

### Good: A declaration named after its connector

```text
order-service/debezium/order-service-outbox.json   ->   PUT /connectors/order-service-outbox/config
```

### Bad: A connector registered by hand

```bash
curl -X POST localhost:8083/connectors -d @connector.json   # not repeatable: fails if it exists, and nobody checks that it runs
```

### Bad: A connector file mounted in the worker

```yaml
  kafka-connect:
    volumes:
      - './order-service/debezium:/kafka/connectors'   # a worker in distributed mode never reads it
```

## Real world examples

- [order-service/debezium/order-service-outbox.json](../../../../../order-service/debezium/order-service-outbox.json): a connector.
- [kafka/register-connectors.sh](../../../../../kafka/register-connectors.sh): the script that registers the declarations.
- [compose.yaml](../../../../../compose.yaml): the service `kafka-connect-init`, with the folder of each microservice.

## Related ADRs

- [ADR-0009: Root Compose development environment](../../docker/0009-root-compose-development-environment.md)
- [ADR-0088: Kafka Connect cluster](0088-kafka-connect-cluster.md)
- [ADR-0090: Credentials in connector configurations](0090-credentials-in-connector-configurations.md)
- [ADR-0091: Outbox capture](../debezium/0091-outbox-capture.md)
