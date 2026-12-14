# ADR-0068: REST adapter packages

## Status

Accepted

## Context

The REST adapter of a domain grows with every use case: a controller and the request records it reads, next to the responses and assemblers that every endpoint answers with. In a single package they are mixed, and it is no longer clear which classes belong to one endpoint and which ones are shared by all of them. The application layer already has one folder per use case ([ADR-0042](../../../architecture/application/0042-application-services.md)), and the domain layer keeps in its root what its parts share ([ADR-0015](../../../architecture/0015-package-by-domain-then-layer.md)).

## Decision

- The REST adapter of a domain (`<domain>/infrastructure/api/rest/`) has one subpackage per use case, named like the folder of the use case in the application layer ([ADR-0042](../../../architecture/application/0042-application-services.md)): for example, `place/`, `get/`, `requestcancellation/` and `changeshippingaddress/`.
- The subpackage of a use case holds its controller and the request records that only it reads ([ADR-0050](0050-request-dtos.md)), with their package-private conversions.
- What several use cases share stays in the `rest/` package itself: the responses and their assemblers ([ADR-0049](0049-response-assemblers.md)) and the reusable request parts (for example, `ShippingAddressRequest`). There is no subpackage for shared classes (`shared/`, `common/`) or for kinds of class (`requests/`, `responses/`, `controllers/`).
- A class that only one use case reads moves to `rest/` when a second use case starts to read it.
- Each subpackage has its own `package-info.java`.
- Tests and fixtures follow the same packages: unit tests sit in the package of the class they test ([ADR-0024](../../../testing/0024-test-naming-and-structure.md)), and the mothers and assertions of the records of a use case live in `utils/mothers/<domain>/api/rest/<use-case>/` and `utils/assertions/<domain>/api/rest/<use-case>/` ([ADR-0020](../../../testing/0020-object-mothers.md), [ADR-0021](../../../testing/0021-custom-assertions.md)).

## Consequences

- Everything an endpoint reads is in one folder, and the root of the adapter shows what every endpoint shares.
- A use case has the same name in the application layer and in its adapter.
- Shared classes are used from other packages, so they and the members the use cases need are `public` (for example, `ShippingAddressRequest.EMPTY`).

## Examples

### Good: One subpackage per use case, shared classes in the root

```text
order/infrastructure/api/rest/
    OrderResponse.java, OrderResponseAssembler.java, AddressResponse.java, ...
    ShippingAddressRequest.java                  read by place and changeshippingaddress
    place/
        PlaceOrderController.java, PlaceOrderRequest.java, PlaceOrderLineRequest.java
    get/
        GetOrderController.java
    requestcancellation/
        RequestOrderCancellationController.java, RequestOrderCancellationRequest.java
    changeshippingaddress/
        ChangeShippingAddressController.java
```

### Bad: Every class of every endpoint in one package

```text
order/infrastructure/api/rest/
    PlaceOrderController.java, PlaceOrderRequest.java, GetOrderController.java, OrderResponse.java, ...
```

### Bad: Subpackages by kind of class

```text
order/infrastructure/api/rest/
    controllers/
    requests/
    responses/
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest): the shared responses, assemblers and request part, and one subpackage per use case.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place): a use case with its controller and the request records only it reads.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/api/rest/place/](../../../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/api/rest/place): the mothers of those records, in the same subpackage.

## Related ADRs

- [ADR-0015: Package by domain, then by layer](../../../architecture/0015-package-by-domain-then-layer.md)
- [ADR-0042: Application services](../../../architecture/application/0042-application-services.md)
- [ADR-0047: REST API conventions](0047-rest-api-conventions.md)
- [ADR-0049: Response assemblers](0049-response-assemblers.md)
- [ADR-0050: Request DTOs](0050-request-dtos.md)
- [ADR-0020: Object mothers](../../../testing/0020-object-mothers.md)
- [ADR-0021: Custom assertions](../../../testing/0021-custom-assertions.md)
- [ADR-0024: Test naming and structure](../../../testing/0024-test-naming-and-structure.md)
- [ADR-0069: One controller per use case](0069-one-controller-per-use-case.md)
