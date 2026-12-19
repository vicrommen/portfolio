# ADR-0090: Credentials in connector configurations

## Status

Accepted

## Context

Kafka Connect stores the configuration of each connector in plain text in its configs topic, and returns it through its REST API (`GET /connectors/<connector>/config`). A password written in a connector is readable by anyone with access to that topic or that API, and a connector declaration is a versioned file ([ADR-0089](0089-connector-declarations.md)), where credentials are never written ([ADR-0011](../../docker/0011-credentials-in-environment-files.md)).

## Decision

- Credentials in a connector configuration are references to a config provider of Kafka Connect, resolved by the worker when the task starts, never values.
- In the development environment, the provider is `env` (`EnvVarConfigProvider`): the worker receives the credentials as environment variables from `.env`, and connectors refer to them as `${env:<VARIABLE>}`.
- The provider only resolves the variables of credentials of connectors (`param.allowlist.pattern`, `^.*_DEBEZIUM_(USER|PASSWORD)$`), so a connector cannot read any other variable of the worker.

## Consequences

- The configs topic and the REST API only show references.
- Changing a credential requires restarting the tasks that use it, since it is resolved when they start.
- A new kind of credential must match the allowlist, or be added to it.

## Examples

### Good: A reference resolved by the worker

```json
"database.password": "${env:ORDER_SERVICE_DB_DEBEZIUM_PASSWORD}"
```

### Bad: The value in the connector

```json
"database.password": "change-me"   // stored in plain text in kafka-connect.configs and returned by the REST API
```

### Bad: A provider that resolves any variable

```yaml
      - 'CONNECT_CONFIG_PROVIDERS_ENV_CLASS=org.apache.kafka.common.config.provider.EnvVarConfigProvider'
      # no allowlist: a connector can read every variable of the worker
```

## Real world examples

- [compose.yaml](../../../../../compose.yaml): the provider, its allowlist and the variables of the worker.
- [order-service/debezium/order-service-outbox.json](../../../../../order-service/debezium/order-service-outbox.json): credentials as references.

## Related ADRs

- [ADR-0011: Credentials in environment files](../../docker/0011-credentials-in-environment-files.md)
- [ADR-0088: Kafka Connect cluster](0088-kafka-connect-cluster.md)
- [ADR-0089: Connector declarations](0089-connector-declarations.md)
- [ADR-0093: Debezium database user](../debezium/0093-debezium-database-user.md)
