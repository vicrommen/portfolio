# ADR-0069: One controller per use case

## Status

Accepted

## Context

Each use case is one application service, named after it ([ADR-0042](../../../architecture/application/0042-application-services.md)). Controllers grouped by resource (`OrderController`) grow with every use case of the resource, receive the application services of all of them and mix their endpoints, the same problem that ADR-0042 avoids in the application layer.

## Decision

- Each use case exposed by a REST API has one controller, and each controller exposes one use case: it calls only the application service of that use case.
- The controller is named after the use case, like its application service, with the `Controller` suffix: `<UseCase>Controller` (for example, `PlaceOrder` is exposed by `PlaceOrderController`).
- It lives in the package of its use case ([ADR-0068](0068-rest-adapter-packages.md)).

## Consequences

- The endpoint of a use case is found by its name, and a new use case never changes an existing controller.
- Each controller declares only the application service it needs.
- There are as many controllers as use cases. The compiler does not prevent a controller from calling a second use case: it is a review rule.

## Examples

### Good: One controller for one use case, named after it

```java
@RestController
public class PlaceOrderController extends ApiV1Controller {

    private final PlaceOrder placeOrder;

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> place(@RequestBody PlaceOrderRequest request) { ... }
}
```

### Bad: One controller for every use case of a resource

```java
@RestController
public class OrderController extends ApiV1Controller {

    private final PlaceOrder placeOrder;
    private final GetOrder getOrder;
    private final RequestOrderCancellation requestOrderCancellation;

    @PostMapping("/orders") ...
    @GetMapping("/orders/{id}") ...
    @PostMapping("/orders/{id}/cancel") ...
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderController.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderController.java): the controller of a use case that creates a resource.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/changeshippingaddress/ChangeShippingAddressController.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/changeshippingaddress/ChangeShippingAddressController.java): the controller of a use case that changes a part of a resource.

## Related ADRs

- [ADR-0042: Application services](../../../architecture/application/0042-application-services.md)
- [ADR-0047: REST API conventions](0047-rest-api-conventions.md)
- [ADR-0068: REST adapter packages](0068-rest-adapter-packages.md)
