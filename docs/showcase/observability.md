# Observability

How the microservices tell what they are doing: traces that follow a request across services, metrics of every use case and of the business, and logs linked to their traces, all in the OpenTelemetry format.

## OpenTelemetry Collector

### Overview

Every microservice sends its traces, metrics and logs with OTLP to a single OpenTelemetry Collector, never to a backend: connecting a backend later changes the configuration of the Collector only. No backend is connected yet, so the Collector writes everything it receives to its own output, where it can be read from the start.

### Where it is used

- [otel-collector/config.yaml](../../otel-collector/config.yaml): the receivers, the processor, the exporter and one pipeline per signal.
- [compose.yaml](../../compose.yaml): the Collector, and the environment variables that tell `order-service` where to export.
- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml): no address, so nothing is exported outside Compose.
- [order-service/build.gradle](../../order-service/build.gradle): the OpenTelemetry starter of Spring Boot.

### How it is used

- Collector: the `contrib` image, with an OTLP receiver over gRPC (`4317`) and HTTP (`4318`), the `health_check` extension (`13133`), and three pipelines, `traces`, `metrics` and `logs`, each one with a `memory_limiter` that refuses data before the Collector runs out of memory, and the `debug` exporter.
- Its image is built `FROM scratch`, without a shell to run a healthcheck: the microservices wait for it to start, not to be healthy, and export again if it is not ready yet.
- Microservices: `spring-boot-starter-opentelemetry` exports with OTLP over HTTP, with no code. The application sets no address; each environment sets it: Compose sets the common endpoint of traces and logs, enables metrics with their own URL, and samples every trace. `bootTestRun` and the tests export nothing.
- The name of the service in the telemetry is its `spring.application.name`.

### How to verify

1. Start the whole system from the repository root (see [Running locally](../../README.md#running-locally)) and check the health of the Collector:

   ```bash
   curl -s http://localhost:13133/
   ```

   Expected: `{"status":"Server available",...}`.

2. Keep an access token in `TOKEN`, as in steps 1 and 2 of [Security](security.md#how-to-verify), and search orders: `curl -s -o /dev/null http://localhost:8080/api/v1/orders -H "Authorization: Bearer $TOKEN"`. Then read what the Collector received:

   ```bash
   sleep 70
   docker compose logs otel-collector --no-log-prefix | grep -oE 'Resource(Traces|Metrics|Log) #0 service.name=order-service' | sort -u
   ```

   Expected: `ResourceLog #0 service.name=order-service`, `ResourceMetrics #0 service.name=order-service` and `ResourceTraces #0 service.name=order-service`: the three signals of the service, named after it. Metrics are exported once a minute, hence the wait: if `ResourceMetrics` is missing, run the last command again.

## Distributed tracing

### Overview

A trace follows a request through every service it reaches. A client that sends the W3C `traceparent` header sees the request inside its own trace. Inside the service, each use case is a span between the request and its adapters. The trace does not stop at the database: the event that the use case stores in the outbox carries the trace context, and Debezium publishes it as Kafka headers, so the service that consumes it continues the same trace, and so do the events that it publishes in turn.

### Where it is used

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/UseCaseObservationAspect.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/UseCaseObservationAspect.java): the span of each use case.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/W3cTraceContextSource.java](../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/W3cTraceContextSource.java): the trace context of the current span, stored with each event.
- [shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261222_0714__add_trace_context_to_outbox_events.sql](../../shared-kernel/src/outboxEvents/resources/db/shared-kernel/outbox-events/V20261222_0714__add_trace_context_to_outbox_events.sql): the columns `trace_parent` and `trace_state` of the outbox.
- [order-service/debezium/order-service-outbox.json](../../order-service/debezium/order-service-outbox.json): the columns sent as the headers `traceparent` and `tracestate`.
- [inventory-service/src/main/resources/application.yaml](../../inventory-service/src/main/resources/application.yaml): the listeners observed, which continue the trace of each event.

### How it is used

- Incoming requests: the default propagator of the OpenTelemetry starter reads `traceparent` and `tracestate`, with no configuration.
- Requests to other services: the `RestClient` is built from the builder of Spring Boot, which is observed, so each request is a span and carries the `traceparent` of the current one.
- Use cases: an aspect of the shared kernel observes every public method of an application service, so each use case is a span named after its class (`PlaceOrder`), with no code in the use cases.
- Outbox: the publisher of the shared kernel stores the `traceparent` and `tracestate` of the current span with each event, in the W3C Trace Context format, so neither the use cases nor the mappers of the events know about traces. Debezium sends them as headers, with the names that OpenTelemetry propagators read.
- Consumers: the listeners of Spring Kafka are observed (`spring.kafka.listener.observation-enabled`), so each event is processed in the trace of its headers. The use case it runs is one more span of that trace.

### How to verify

1. With the system running and a token in `TOKEN`, as in the previous section, create a product and keep its id in `KEYBOARD`, as in step 2 of [REST API](rest-api.md#how-to-verify). Then place an order of it inside a trace of your own, and keep the URL of the order:

   ```bash
   TRACE=$(openssl rand -hex 16)
   ORDER=$(curl -s -D - -o /dev/null -X POST http://localhost:8080/api/v1/orders -H "Authorization: Bearer $TOKEN" \
     -H 'Content-Type: application/json' -H "traceparent: 00-$TRACE-$(openssl rand -hex 8)-01" -d '{
     "lines": [{"productId": "'$KEYBOARD'", "quantity": 2}],
     "shippingAddress": {"line1": "Calle Mayor 1", "city": "Madrid", "postalCode": "28013", "country": "ES"}
   }' | grep -i '^location' | tr -d '\r' | awk '{print $2}')
   ```

2. Read the spans of your trace that the Collector received:

   ```bash
   docker compose logs otel-collector --no-log-prefix | grep "$TRACE" | cut -c1-120
   ```

   Expected: several spans of your trace id, among them `http post /api/v1/orders <your trace id> <span id> ... status=201` and `PlaceOrder <your trace id> <span id> use.case.name=PlaceOrder`: the request continued your trace, and the use case is a span of its own. So does the request to the catalog: `http get /api/v1/available-products <your trace id> ...` and `SearchAvailableProducts <your trace id> ...` are spans of `catalog-service`.

3. Read the event of the order in Kafka, with its headers:

   ```bash
   docker compose exec -T kafka-1 /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server kafka-1:9092 \
     --topic order-service.order.events --from-beginning --timeout-ms 10000 --formatter-property print.headers=true 2>/dev/null \
     | grep "${ORDER##*/}" | cut -f1
   ```

   Expected: `id:...,eventType:order.placed.v1,occurredAt:...,traceparent:00-<your trace id>-<span id>-01,tracestate:null`. The span id is the one of `PlaceOrder` in step 2: a consumer of the event continues the trace from the use case that published it. `tracestate` is null, since your trace carries no vendor data.

4. Follow a trace across two services: create a product in `catalog-service`, whose event registers a stock in `inventory-service`:

   ```bash
   TRACE=$(openssl rand -hex 16)
   curl -s -o /dev/null -w '%{http_code}\n' -X POST http://localhost:8082/api/v1/products -H "Authorization: Bearer $TOKEN" \
     -H 'Content-Type: application/json' -H "traceparent: 00-$TRACE-$(openssl rand -hex 8)-01" \
     -d '{"name": "Running shoes", "description": "Light shoes", "price": {"amount": "49.90", "currency": "EUR"}}'
   sleep 10
   docker compose logs otel-collector --no-log-prefix | grep "$TRACE" | cut -c1-120
   ```

   Expected: `201`, and spans of both services in your trace: `CreateProduct` in `catalog-service`, and `catalog-service.product.events process` and `RegisterStockOnProductCreated` in `inventory-service`.

5. Run the tests of the trace context in the outbox, from the repository root, with Docker running:

   ```bash
   cd shared-kernel
   ./gradlew integrationTest --tests '*PostgreSqlEventPublisherIntegrationTest'
   ```

   Expected: `BUILD SUCCESSFUL`. The report in `build/reports/tests/integrationTest/index.html` lists `storesTheTraceContextOfTheSpanThatPublishesIt`, `storesNoTraceStateWhenTheTraceHasNoVendorData` and `storesNoTraceContextOutsideATrace`, among the other tests of the publisher.

## Metrics

### Overview

Every use case has a timer, with its outcome, and every event published through the outbox is counted, without any code in the use cases: both come from the shared kernel. On top of them, a use case records the figures that the business follows, such as the amount ordered or the units sold of each product. What it measures is a decision of the application, behind a port without any technology; Micrometer is only its adapter. Metrics are recorded only once the transaction of the use case is committed, so a use case that is rolled back records nothing.

### Where it is used

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/application/metrics/Metrics.java](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/application/metrics/Metrics.java): the port of the business metrics, in the application layer.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/MicrometerMetrics.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/MicrometerMetrics.java): its Micrometer adapter, which waits for the commit.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetrics.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetrics.java): the metrics that placing an order records.
- [shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/](../../shared-kernel/src/outboxEvents/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox): the decorator of the outbox publisher that notifies its observers, and the observer that counts the events.

### How it is used

- Use cases: the observation of each use case ([Distributed tracing](#distributed-tracing)) is also a timer, `use.case`, tagged with `use.case.name` and `error` (`none` or the simple name of the exception).
- Published events: the bean of the outbox port is a decorator that publishes with the adapter and then notifies its observers, so they work whatever adapter stores the events. The observer of the shared kernel counts `outbox.events`, tagged with the name of the domain event, once the transaction is committed.
- Business metrics: `PlaceOrder` creates its `PlaceOrderMetrics` from the `Metrics` port, and calls it once the order is stored. It records `orders.placed.amount`, a distribution tagged with the currency, and `orders.placed.product.units`, a counter tagged with the id of the product. Tags have a bounded set of values: never the id of an order.

### How to verify

1. With the system running and the order of the previous section placed, read a missing order, to make a use case fail: `curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/api/v1/orders/$(uuidgen) -H "Authorization: Bearer $TOKEN"`. Expected: `404`.

2. Wait for the next export, up to a minute, and read the metrics that the Collector received:

   ```bash
   sleep 60
   docker compose logs otel-collector --no-log-prefix --since 70s | grep -E '^(use\.case|orders\.placed\.[a-z.]+|outbox\.events)\{' | sort -u
   ```

   Expected, among others:

   ```text
   orders.placed.amount{currency=EUR} count=1 sum=179.8 1
   orders.placed.product.units{product.id=<the id of the product>} 2
   outbox.events{event=OrderPlaced} 1
   use.case{error=none,use.case.name=PlaceOrder} count=1 sum=<milliseconds> 1
   use.case{error=OrderNotFoundException,use.case.name=GetOrder} count=1 sum=<milliseconds> 1
   ```

   The figures grow with the orders you place. Stop everything with `docker compose down`.

3. Run the tests of the metrics, from the repository root:

   ```bash
   cd shared-kernel
   ./gradlew test --tests '*UseCaseObservationAspectTest' --tests '*MicrometerMetricsTest' \
     integrationTest --tests '*ObservedEventPublisherIntegrationTest' --tests '*MicrometerPublishedEventCounterIntegrationTest'
   cd ../order-service
   ./gradlew test --tests '*PlaceOrderMetricsTest'
   ```

   Expected: `BUILD SUCCESSFUL` twice. Among the tests: `recordsTheErrorOfAFailedUseCase`, `recordsNothingWhenTheTransactionIsRolledBack`, `doesNotNotifyAnEventThatTheAdapterRejects`, `doesNotCountAnEventWhoseTransactionIsRolledBack` and `countsTheUnitsOfEachProductOfTheOrder`.

## Logs

### Overview

Each use case logs its outcome, with the ids of what it changed and never any personal data, so what happened to an order is found in the logs by its id. Logs are written with SLF4J as usual, and the shared kernel also sends them to OpenTelemetry, with the trace of the request that wrote them: from a log line you reach its trace, and from a trace its logs.

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java): a change at `INFO` and a repeated request at `DEBUG`, without the reason written by the customer.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java): a read at `DEBUG`, with its criteria.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/opentelemetry/OpenTelemetryLogbackAppenderInstaller.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/opentelemetry/OpenTelemetryLogbackAppenderInstaller.java): the OpenTelemetry appender added to Logback.

### How it is used

- Levels: `INFO` when a use case changes an order, with its ids and its new status or version; `DEBUG` when it changes nothing and for reads. Errors are not logged by the use cases: the API logs every error it answers, with its error id.
- No personal data: neither the address nor the cancellation reason, only ids, statuses, versions and counts.
- Export: the shared kernel adds the OpenTelemetry appender of Logback to the root logger and connects it to the SDK of Spring Boot, without a `logback-spring.xml` and without changing the code that logs. A microservice gets it by adding the appender as a runtime dependency.

### How to verify

1. Start the whole system, and place an order inside a trace of your own, as in step 1 of [Distributed tracing](#how-to-verify-1), with a token in `TOKEN`. Then read the log of the use case in the service and in the Collector:

   ```bash
   docker compose logs order-service --no-log-prefix | grep "$TRACE"
   docker compose logs otel-collector --no-log-prefix | grep -B2 'placed by customer'
   ```

   Expected: in the service, `INFO ... [<your trace id>-<span id>] ...PlaceOrder : Order <id> placed by customer <id> with 1 lines`, with the span id of `PlaceOrder`; in the Collector, the same line in a `ResourceLog` of `service.name=order-service`, under the scope of `PlaceOrder`. Stop everything with `docker compose down`.

2. Run the tests of the appender:

   ```bash
   cd shared-kernel
   ./gradlew test --tests '*OpenTelemetryLogbackAppenderInstallerTest'
   ```

   Expected: `BUILD SUCCESSFUL`, with `sendsTheLogsWrittenWithSlf4jToOpenTelemetry`, `keepsTheTraceContextOfTheLog` and `addsTheAppenderOnlyOnce`.

## Related ADRs

- [ADR-0097: OpenTelemetry Collector for development](../adrs/infrastructure/observability/opentelemetry/0097-opentelemetry-collector-for-development.md)
- [ADR-0098: Telemetry export](../adrs/infrastructure/observability/opentelemetry/0098-telemetry-export.md)
- [ADR-0099: Use case observations](../adrs/infrastructure/observability/opentelemetry/0099-use-case-observations.md)
- [ADR-0100: Business metrics of the use cases](../adrs/infrastructure/observability/opentelemetry/0100-business-metrics-of-the-use-cases.md)
- [ADR-0101: Use case logs](../adrs/architecture/application/0101-use-case-logs.md)
- [ADR-0102: OpenTelemetry Logback appender](../adrs/infrastructure/observability/opentelemetry/0102-opentelemetry-logback-appender.md)
- [ADR-0078: Transactional outbox](../adrs/architecture/0078-transactional-outbox.md)
- [ADR-0080: Outbox table](../adrs/infrastructure/database/0080-outbox-table.md)
- [ADR-0092: Outbox message format](../adrs/infrastructure/messaging/debezium/0092-outbox-message-format.md)
- [ADR-0115: Consumer configuration](../adrs/infrastructure/messaging/kafka/0115-consumer-configuration.md)
