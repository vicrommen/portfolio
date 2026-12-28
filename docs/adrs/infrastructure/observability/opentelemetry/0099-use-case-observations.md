# ADR-0099: Use case observations

## Status

Accepted

## Context

The traces and metrics of Spring Boot cover the requests and the adapters (HTTP, the database), but not the use cases between them: how long each one takes and how often it fails, whatever adapter called it. Writing that in every application service ([ADR-0042](../../../architecture/application/0042-application-services.md)) repeats the same code, and a new use case without it goes unnoticed.

## Decision

- Every use case is observed by `UseCaseObservationAspect`, in the `spring` feature of the shared kernel ([ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)): the application services contain no observation code.
- It intercepts each call to a public method of an application service: a class annotated with `@Service` in an `application` package.
- Each call is a Micrometer observation named `use.case`, from which Micrometer records:
  - A timer `use.case`, tagged with `use.case.name` (the simple name of the class, for example `PlaceOrder`) and `error` (the simple name of the exception thrown, or `none`).
  - A span named after the use case, child of the span of the request and parent of the spans of its adapters.
- An exception that is an expected situation, not a failure of the use case, is not recorded as an error, neither in the timer (`error` is `none`) nor in the span, and still reaches the caller. The aspect keeps them in a closed list, `NOT_ERRORS`, which holds only `MessageAlreadyProcessedException`: a message delivered more than once ([ADR-0111](../../../architecture/0111-transactional-inbox.md)).
- Its tags have a closed set of values: never an id or any value of the request. The ids of a use case go to its logs.
- It runs before any other advice (`@Order(HIGHEST_PRECEDENCE)`), so it wraps the transaction of the use case ([ADR-0044](../../../architecture/application/0044-transactional-application-services.md)): its time includes the commit, and a failed commit is recorded with its error.
- `UseCaseObservationAutoConfiguration` creates it only when the microservice has AspectJ and an `ObservationRegistry`: a microservice gets it with `spring-boot-starter-aspectj`.
- The aspect is unit tested in the shared kernel, with sample application services and a test observation registry.

## Consequences

- Every use case, existing or new, has its time, its rate and its errors, as metrics and in its traces, without any code.
- A trace shows which use case served a request, and which of its adapters took the time.
- A use case is found by the name of its class: renaming the class renames its metric.
- A burst of repeated messages does not raise the errors of a use case, but they count as calls to it: its timer does not tell them from the messages it processed.
- A public method of a `@Service` in `application` that is not a use case is observed too.
- Self-invocations are not observed: only calls through the Spring proxy are.

## Examples

### Good: A use case without observation code

```java
@Service
public class PlaceOrder {

    @Transactional
    public Order place(...) {
        // observed as use.case{use.case.name=PlaceOrder}
    }
}
```

### Bad: An observation written in the use case

```java
public Order place(...) {
    return Observation.createNotStarted("place.order", registry).observe(() -> ...);   // repeated in every use case
}
```

### Bad: An id as a tag

```java
observation.lowCardinalityKeyValue("order.id", orderId.toString());   // a new time series per order
```

### Bad: The observation inside the transaction

```java
@Aspect
@Order(Ordered.LOWEST_PRECEDENCE)   // runs within @Transactional: a failed commit is recorded as a success
class UseCaseObservationAspect {
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/UseCaseObservationAspect.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/UseCaseObservationAspect.java): the aspect.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/UseCaseObservationAutoConfiguration.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/UseCaseObservationAutoConfiguration.java): created only with AspectJ and an observation registry.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/UseCaseObservationAspectTest.java](../../../../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/UseCaseObservationAspectTest.java): the tests of the aspect, with sample services.

## Related ADRs

- [ADR-0042: Application services](../../../architecture/application/0042-application-services.md)
- [ADR-0044: Transactional application services](../../../architecture/application/0044-transactional-application-services.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0098: Telemetry export](0098-telemetry-export.md)
- [ADR-0111: Transactional inbox](../../../architecture/0111-transactional-inbox.md)
