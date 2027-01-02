# REST API

How the microservices expose their use cases over HTTP: versioned paths, one controller per use case, one standard format for every error, versions as ETags, idempotency keys, searches in the query string and one JSON type per value.

## Endpoints, one per use case

### Overview

Each use case is exposed by its own endpoint, under the major version of the API (`/api/v1`). Every use case has one controller named after it, in a package of its own with the requests only it reads, while the responses and the request parts that several endpoints share stay together. Requests and responses are records of standard types, never domain objects, so the JSON does not follow the domain model.

| Use case | Endpoint | Answer |
|---|---|---|
| Place an order | `POST /api/v1/orders` | `201` with `Location` and `ETag` |
| Get an order | `GET /api/v1/orders/{id}` | `200` with `ETag`, or `304` with `If-None-Match` |
| Search orders | `GET /api/v1/orders?status[eq]=PENDING&sort=createdAt,desc` | `200` with a page of orders, without `ETag` |
| Change its shipping address | `PATCH /api/v1/orders/{id}/shipping-address` with `If-Match` | `200` with the new `ETag` |
| Request the cancellation of a confirmed order | `POST /api/v1/orders/{id}/cancel` with `If-Match` | `200` with the new `ETag` |
| Adjust the stocks of several products | `POST /api/v1/stocks/adjustments` with `Idempotency-Key` | `200` with the adjustment and its `ETag` |
| Get the stock of a product | `GET /api/v1/stocks/{productId}` | `200` with `ETag`, or `304` with `If-None-Match` |
| Search stocks | `GET /api/v1/stocks?productName[contains]=shoes&sort=quantity,desc` | `200` with a page of stocks, without `ETag` |
| Create a product | `POST /api/v1/products` | `201` with `Location` and `ETag` |
| Get a product | `GET /api/v1/products/{id}` | `200` with `ETag`, or `304` with `If-None-Match` |
| Search products | `GET /api/v1/products?name[contains]=shoes&priceCurrency[eq]=EUR&sort=priceAmount` | `200` with a page of products, without `ETag` |
| Search the products that can be bought, for buyers | `GET /api/v1/available-products?id[in]=<id>&id[in]=<id>` | `200` with a page of available products, without their status or dates, and without `ETag` |
| Update a product, only the members that are sent | `PATCH /api/v1/products/{id}` with `If-Match` | `200` with the new `ETag` |
| Discontinue a product | `POST /api/v1/products/{id}/discontinue` with `If-Match` | `200` with the new `ETag` |
| Make a discontinued product available again | `POST /api/v1/products/{id}/enable` with `If-Match` | `200` with the new `ETag` |

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/): the responses, their assemblers and the shared request parts, and one package per use case.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderController.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderController.java): the controller of a use case, with the requests only it reads next to it.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/changeshippingaddress/ChangeShippingAddressController.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/changeshippingaddress/ChangeShippingAddressController.java): a change based on `If-Match`, whose body is a request part shared with another use case.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/api/rest/update/UpdateProductRequest.java](../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/api/rest/update/UpdateProductRequest.java): the request of a partial update, whose members can all be left out.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiV1Controller.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiV1Controller.java): sets the version of every controller.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/](../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order): one end-to-end test class per use case.

### How it is used

- Controllers extend `ApiV1Controller` and only translate: they pass the request to the application service of their use case as standard Java values, and answer the aggregate it returns through its assembler, with its ETag.
- Requests are not validated in the API: missing values are `null`, and the domain rejects them with its error code and the name of the value.
- A product is updated partially: the members that are not sent keep their value, also the amount or the currency of the price on their own. The request gives each member as an `Optional`, and the domain resolves the empty ones and validates the result.
- Responses are built by one assembler per object, so an order is answered in the same way by every endpoint.

### How to verify

1. Start the whole system from the repository root (see [Running locally](../../README.md#running-locally)) and wait until `curl http://localhost:8080/actuator/health` answers `{"status":"UP"}`, and keep an access token in `TOKEN`, as in steps 1 and 2 of [Security](security.md#how-to-verify). A token lasts five minutes: when a request answers `401` with `authentication.invalid-token`, get a new one.
2. Create a product in `catalog-service`, keep its id in `KEYBOARD`, and place an order of two units. The request only has the product and the quantity: its name and its price come from the catalog (see [Requests between microservices](distributed-systems.md#requests-between-microservices)).

   ```bash
   KEYBOARD=$(curl -s -X POST http://localhost:8082/api/v1/products -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
     -d '{"name": "Mechanical keyboard", "description": "Brown switches", "price": {"amount": "89.90", "currency": "EUR"}}' | jq -r .id)
   curl -i -X POST http://localhost:8080/api/v1/orders -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{
     "lines": [{"productId": "'$KEYBOARD'", "quantity": 2}],
     "shippingAddress": {"line1": "Calle Mayor 1", "city": "Madrid", "postalCode": "28013", "country": "ES"}
   }'
   ```

   Expected: `201` with `ETag: "0"`, a `Location` header with the URL of the order, and the order as `PENDING`, with a total of `"179.80"` EUR.
3. Keep the URL of the order: `ORDER=<the value of Location>`.
4. Read it: `curl -i $ORDER -H "Authorization: Bearer $TOKEN"`. Expected: `200` with `ETag: "0"` and the same order.
5. Read it again with the ETag you have: `curl -i $ORDER -H "Authorization: Bearer $TOKEN" -H 'If-None-Match: "0"'`. Expected: `304` without a body.
6. Change its shipping address, based on the version you read:

   ```bash
   curl -i -X PATCH $ORDER/shipping-address -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -H 'If-Match: "0"' \
     -d '{"line1": "Rue de Rivoli 10", "city": "Paris", "postalCode": "75001", "country": "FR"}'
   ```

   Expected: `200` with `ETag: "1"` and the new address.
7. Change it again with the version you read before that change:

   ```bash
   curl -i -X PATCH $ORDER/shipping-address -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -H 'If-Match: "0"' \
     -d '{"line1": "Calle Mayor 1", "city": "Madrid", "postalCode": "28013", "country": "ES"}'
   ```

   Expected: `412` with `"code":"resource.version-conflict"`: the order changed since that version. Without `If-Match`, the same request is answered with `428` and `"code":"if-match.required"`.
8. Request its cancellation with the current version:

   ```bash
   curl -i -X POST $ORDER/cancel -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -H 'If-Match: "1"' \
     -d '{"cancellationReason": "Ordered by mistake"}'
   ```

   Expected: `409` with `"code":"order.status-not-allowed"` and `"detail":"cancellation cannot be requested in status PENDING"`. Only a confirmed order can be cancelled, and nothing confirms the orders yet.
9. Create a product in `catalog-service`, and keep its URL:

    ```bash
    PRODUCT=$(curl -s -D - -o /dev/null -X POST http://localhost:8082/api/v1/products -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
      -d '{"name": "Trail running shoes", "description": "Grip for mountain trails", "price": {"amount": "50.00", "currency": "EUR"}}' \
      | tr -d '\r' | awk 'tolower($1)=="location:"{print $2}')
    ```

10. Change only the amount of its price:

    ```bash
    curl -i -X PATCH $PRODUCT -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -H 'If-Match: "0"' \
      -d '{"price": {"amount": "60.00"}}'
    ```

    Expected: `200` with `ETag: "1"`, a price of `"60.00"` still in `EUR`, and the same name and description.
11. Run the end-to-end tests of every endpoint (Docker needed):

    ```bash
    cd order-service
    ./gradlew endToEndTest
    ```

    Expected: `BUILD SUCCESSFUL`. The report lists `PlaceOrderEndToEndTest`, `GetOrderEndToEndTest`, `SearchOrdersEndToEndTest`, `ChangeShippingAddressEndToEndTest` and `RequestOrderCancellationEndToEndTest`.

## Error responses (RFC 9457)

### Overview

Every error of every endpoint is answered with the same RFC 9457 problem detail, built in a single place of the shared kernel instead of in each controller. Besides the standard members it carries a stable `code` that clients can react to, the `field` of the rejected value, and an `errorId` that is also written to the log, so a reported error can be found. The `field` is the JSON path of the request, with its position in a list, even when the domain names the value in another way: the domain calls the city of an address `city`, and the error names `shippingAddress.city`. Unexpected errors never expose their cause.

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "shippingAddress.city must not be blank",
  "instance": "/api/v1/orders",
  "code": "value.blank",
  "field": "shippingAddress.city",
  "errorId": "E-20261209T101530Z-3f2a9c1b"
}
```

### Where it is used

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiExceptionHandler.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiExceptionHandler.java): domain exceptions, HTTP protocol errors and Spring MVC errors, including JSON values of the wrong type, named by their path (`lines[0].productId`).
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainFieldNames.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainFieldNames.java) and [DomainName.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainName.java): the translation of the names of the domain into the names of the request, declared on the record of each body (`PlaceOrderRequest`) or on the parameters of the handler.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/PersistenceExceptionHandler.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/PersistenceExceptionHandler.java): version conflicts (412).
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/AuthenticationExceptionHandler.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/AuthenticationExceptionHandler.java): requests without a valid access token (401).
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiRestAutoConfiguration.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiRestAutoConfiguration.java): registers the handlers in every servlet microservice.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/](../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest): unit tests of every translation.

### How it is used

- Controllers never build error bodies: the domain throws its exceptions with their code and the public name of the rejected value, and the `@RestControllerAdvice` translates them (400 for invalid values, 409 for business rules, 503 when something that the use case needs cannot answer now).
- The domain names each rejected value, with its position in a list (`lines[1].quantity`), and keeps that name apart from the reason. The record of the body declares only the paths that the domain names in another way, such as `@DomainName(origin = "city", target = "shippingAddress.city")`, and the handler translates the name keeping its positions. Neither the domain nor the requests change their names. The parameters of the query string, the path or the headers are mapped in the same way, with `@DomainName` on the parameter of the handler (`@DomainName(origin = "criteria.page", target = "page")`). Names without a mapping are kept as the domain gives them.
- The handlers live in the `spring` feature of the shared kernel and are registered by an auto-configuration. Spring MVC, Spring's data access exceptions and Jackson are compile-only: each handler is only registered when its library is present, so the shared kernel adds no library to a microservice.
- Only version conflicts are client errors among the persistence failures (412): a duplicated key or any other integrity violation is a 500, because identifiers are generated by the server and the client cannot fix it. No handler inspects database errors, so the shared kernel stays independent of the database.
- A request without an access token, or with one that is not valid, is answered in the same format, with `401` and the codes `authentication.required` or `authentication.invalid-token`, although it is rejected by the security filters before Spring MVC (see [Security](security.md)).
- The `errorId` is stamped with the application clock, and the error is logged with it: 5xx with the stack trace, 4xx in one line.

### How to verify

1. Run the unit tests of the handlers (no Docker needed):

   ```bash
   cd shared-kernel
   ./gradlew test --tests '*infrastructure.api.rest*'
   ```

   Expected: `BUILD SUCCESSFUL`. The report lists, among others, `answersAnInvalidValueWithBadRequestNamingTheField`, `namesAnInvalidValueAsTheBodyOfTheRequestDoes`, `answersAValueOfTheWrongTypeNamingItsJsonPath`, `answersAnUnexpectedExceptionWithoutExposingIt` and `answersAVersionConflictWithPreconditionFailed`, and `DomainFieldNamesTest` with `translatesAMappedNameKeepingItsPositions`, `translatesANameIntoAPathInsideAnotherMember`, `translatesAMappedNameIntoAQueryParameter`, `translatesTheNamesOfTheBodyAndOfAParameterOfTheSameRequest` and `keepsANameThatIsNeitherMappedNorInTheBody`.
2. Start the whole system from the repository root (see [Running locally](../../README.md#running-locally)), keep an access token in `TOKEN`, as in steps 1 and 2 of [Security](security.md#how-to-verify), and place an order whose second line has no units:

   ```bash
   curl -i -X POST http://localhost:8080/api/v1/orders -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{
     "lines": [{"productId": "3f6c2b9e-5a41-4d7e-9b0a-1c2d3e4f5a6b", "quantity": 2},
               {"productId": "7a1d4c2e-9b3f-4e6a-8c5d-0f1e2d3c4b5a", "quantity": 0}],
     "shippingAddress": {"line1": "Calle Mayor 1", "city": "Madrid", "postalCode": "28013", "country": "ES"}
   }'
   ```

   Expected: `400` with `"code":"value.too-small"`, `"field":"lines[1].quantity"` and `"detail":"lines[1].quantity must be at least 1, but was 0"`: the JSON path of the request, with the position of the line.
3. Send it again with a valid quantity and `"city": " "` in the shipping address. Expected: `400` with `"code":"value.blank"`, `"field":"shippingAddress.city"` and `"detail":"shippingAddress.city must not be blank"`, although the domain calls it `city`.

## ETags and conditional requests

### Overview

Every resource is answered with its version as a strong ETag (`"3"`), and every change of an existing resource must send it back in `If-Match`. So a client never overwrites a change it has not seen: an outdated version is answered with `412`, a missing `If-Match` with `428` and a malformed one with `400`, each with its error code. Reads accept `If-None-Match` and are answered with `304 Not Modified`, without a body, when the client already has the current version.

```http
GET /api/v1/orders/0b7e4a1e-6f0c-4a8e-9d1b-2f3c4d5e6f70
HTTP/1.1 200 OK
ETag: "3"

POST /api/v1/orders/0b7e4a1e-6f0c-4a8e-9d1b-2f3c4d5e6f70/cancel
If-Match: "3"
```

### Where it is used

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ETags.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ETags.java): converts a version into its ETag, and reads the version of an `If-Match` header.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ETaggedResponses.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ETaggedResponses.java): the `200` and `201` responses with the ETag of the resource.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/IfMatchRequiredException.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/IfMatchRequiredException.java) and [InvalidIfMatchException.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/InvalidIfMatchException.java): the `428` and `400` errors of the header.

### How it is used

- The ETag is the version of the aggregate that optimistic locking checks, so the same number protects the database and the API: the controller passes the version of `If-Match` to the application service, the domain bases the change on it, and persistence rejects it if the order changed in between.
- Controllers never write the header: they return `ETaggedResponses`, built from the stored aggregate.
- The `304` comes from Spring MVC, which compares `If-None-Match` with the ETag of the response on every `GET`.

### How to verify

1. Run the unit tests of ETags (no Docker needed):

   ```bash
   cd shared-kernel
   ./gradlew test --tests '*infrastructure.api.rest.ETag*'
   ```

   Expected: `BUILD SUCCESSFUL`. The report lists `ETagsTest` (among others, `requiresTheIfMatchHeader` and `rejectsAnIfMatchHeaderThatIsNotTheETagOfAVersion`, with a weak ETag, `*` and a list among its cases) and `ETaggedResponsesTest` (among others, `aReadOfTheSameVersionIsNotModified`).

## Idempotent requests

### Overview

An adjustment of stock is relative ("3 units leave"), so applying it twice moves the units twice, and a client that gets no response cannot know whether it was applied. The client sends a UUID of its own in `Idempotency-Key`, one per operation, and the same one to retry it: a repeated request changes nothing and answers the adjustment already applied, even if there are no units left. The same key with other units is a conflict (`409`), and an adjustment that takes too long is rolled back and answered with `503`, so it can be retried with the same key.

```http
POST /api/v1/stocks/adjustments
Idempotency-Key: 5f6ff88b-a76f-4a2b-94f6-4b082c7b1a76

{"adjustments": [{"productId": "a9ec3d84-4795-4d4c-acb2-b96a5c54344e", "change": -3}]}
```

### Where it is used

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/IdempotencyKeys.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/IdempotencyKeys.java): reads the header, and rejects a missing or malformed one.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/api/rest/adjust/AdjustStocksController.java](../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/api/rest/adjust/AdjustStocksController.java): the endpoint, which passes the key as the id of the adjustment.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/application/adjust/AdjustStocks.java](../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/application/adjust/AdjustStocks.java): recognizes a repeated operation by its id.
- [inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/adjustment/AdjustStocksEndToEndTest.java](../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/adjustment/AdjustStocksEndToEndTest.java): a repeated request, two simultaneous ones, and the retry after a `503`.

### How it is used

- The key is not stored apart: it is the id of the adjustment that the operation stores, so the operation and the proof that it was applied are committed together.
- The use case looks for that adjustment once it has the stocks locked ([Pessimistic locking](persistence.md#pessimistic-locking)), so two simultaneous requests with the same key are applied once: the second one waits, and then finds the adjustment of the first one.
- `PersistenceExceptionHandler` answers `503` with `server.timeout` in every microservice when a transaction exceeds its time limit.

### How to verify

1. Start the whole system and keep an access token in `TOKEN`, as in steps 1 and 2 of [Security](security.md#how-to-verify). From the repository root, store the stock of a product, since no endpoint registers it:

   ```bash
   PRODUCT=$(cat /proc/sys/kernel/random/uuid)
   docker compose exec -T inventory-service-db psql -U "$INVENTORY_SERVICE_DB_USER" -d inventory_service \
     -c "INSERT INTO stocks (product_id, product_name, quantity, reserved, created_at, updated_at, version) VALUES ('$PRODUCT', 'Running shoes', 0, 0, now(), now(), 0)"
   ```

   Expected: `INSERT 0 1`.
2. Define a command that adjusts it with a key and a change, and run it with a new key:

   ```bash
   adjust() {
     curl -s -w '\n%{http_code}\n' -X POST http://localhost:8081/api/v1/stocks/adjustments -H "Authorization: Bearer $TOKEN" \
       -H 'Content-Type: application/json' -H "Idempotency-Key: $1" -d "{\"adjustments\": [{\"productId\": \"$PRODUCT\", \"change\": $2}]}"
   }
   KEY=$(cat /proc/sys/kernel/random/uuid)
   adjust $KEY 5
   ```

   Expected: `200` with the adjustment: the key as its `id`, `"status":"CONFIRMED"` and `"change":5`.
3. Send the same request again, `adjust $KEY 5`. Expected: `200` with the same adjustment, also its `createdAt`: it was not applied again.
4. Use the key for another change, `adjust $KEY 6`. Expected: `409` with `"code":"adjustment.conflicting"`.
5. Get the stock: `curl -i http://localhost:8081/api/v1/stocks/$PRODUCT -H "Authorization: Bearer $TOKEN"`. Expected: `200` with `ETag: "1"` and `"quantity":5`: only the first request changed it.
6. Get it again with the ETag you have, adding `-H 'If-None-Match: "1"'`. Expected: `304` without a body.

## Searches in the query string

### Overview

A search receives its filters, sorts and page in the query string, with one syntax for every endpoint of every microservice. A filter writes its operator next to its field, `createdAt[gte]=...`, so a range on one field or a list of values needs no other convention, and every filter must be met. The syntax is read once, in the shared kernel, into the criteria of the domain, which keeps applying its own rules: an endpoint only declares its parameters. Errors name the parameter as the client wrote it, operator included, and an unknown parameter is rejected instead of ignored, so a typo never answers a search without its filter.

| Part | Syntax | Default |
|---|---|---|
| Filter | `field[operator]=value`: `eq`, `ne`, `gt`, `gte`, `lt`, `lte`, `contains`, `in`, `nin`, `between` | none |
| Several values | `status[in]=CONFIRMED&status[in]=CANCELLED`; `createdAt[between]=<from>,<to>` | |
| Sort | `sort=field` or `sort=field,asc\|desc`, repeated in order | the id, ascending, always last |
| Page | `page` (from `0`) and `size` (`1` to `100`) | `0` and `20` |

### Where it is used

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/CriteriaQueryString.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/CriteriaQueryString.java): reads the query string into the criteria, and rejects a parameter that breaks the syntax.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/FilterParameter.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/FilterParameter.java): the only place that knows how a filter is written, to read it and to name it in an error.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/QueryStringBracketsCustomizer.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/QueryStringBracketsCustomizer.java): lets Tomcat accept the brackets unencoded, as `curl -g` sends them.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/search/SearchOrdersController.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/search/SearchOrdersController.java): a search endpoint.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/SearchOrdersEndToEndTest.java](../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/SearchOrdersEndToEndTest.java): every part of the syntax over a fixed set of orders, and every rejection.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/api/rest/search/SearchStocksController.java](../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/api/rest/search/SearchStocksController.java): the same syntax in another microservice, with text and integer filters, tested by [SearchStocksEndToEndTest](../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/stock/SearchStocksEndToEndTest.java).
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/api/rest/search/SearchProductsController.java](../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/api/rest/search/SearchProductsController.java): the same syntax in another microservice, with a price searched by its amount and its currency.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/api/rest/searchavailable/SearchAvailableProductsController.java](../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/api/rest/searchavailable/SearchAvailableProductsController.java): another search of the same aggregate, for buyers, with fewer searchable fields and only the available products.

### How it is used

- The controller receives the whole query string as a `MultiValueMap`, and `page` and `size` with their defaults, and passes them to `CriteriaQueryString.parse`. `@DomainName` on those parameters names the errors of the domain as the request does (`criteria.page` is `page`).
- A syntax error (an unknown parameter, a filter without operator, an operator in capitals, a malformed sort) is `400` `request.invalid-format`, with the parameter in `field`.
- The rules of the criteria and of the white list of the use case (the fields, operators and values it accepts) are applied by the domain, with their own codes; a rejected filter is named as its parameter, `createdAt[lt]`.
- The answer is the page of orders, with its total of items and pages, and without an ETag: a client gets an order before changing it.

### How to verify

1. Start the whole system from the repository root (see [Running locally](../../README.md#running-locally)) and wait until `curl http://localhost:8080/actuator/health` answers `{"status":"UP"}`, and keep an access token in `TOKEN`, as in steps 1 and 2 of [Security](security.md#how-to-verify). A token lasts five minutes: when a request answers `401` with `authentication.invalid-token`, get a new one.
2. Keep the current moment, `SINCE=$(date -u +%Y-%m-%dT%H:%M:%SZ)`, and place two orders as in step 2 of [Endpoints](#how-to-verify), the second one a second later and of another product, created with `"name": "Wireless mouse"`.
3. Search the orders placed since then, newest first, one per page (`-g` sends the brackets as they are):

   ```bash
   curl -g -i "http://localhost:8080/api/v1/orders?createdAt[gte]=$SINCE&sort=createdAt,desc&size=1" -H "Authorization: Bearer $TOKEN"
   ```

   Expected: `200` without an `ETag`, with the `Wireless mouse` order in `items` and `"page":0,"size":1,"totalItems":2,"totalPages":2`.
4. Ask for the second page, adding `&page=1`. Expected: the `Mechanical keyboard` order, with `"page":1`.
5. Filter by a list of statuses, repeating the parameter:

   ```bash
   curl -g "http://localhost:8080/api/v1/orders?createdAt[gte]=$SINCE&status[in]=PENDING&status[in]=CANCELLED" -H "Authorization: Bearer $TOKEN"
   ```

   Expected: both orders, `"totalItems":2`.
6. Use an operator that the field does not support: `curl -g -i "http://localhost:8080/api/v1/orders?status[gt]=PENDING" -H "Authorization: Bearer $TOKEN"`. Expected: `400` with `"code":"criteria.filter.operator-unsupported"`, `"field":"status[gt]"` and `"detail":"status[gt] must be one of [EQ, NE, IN, NIN], but was GT"`.
7. Send an unknown parameter: `curl -g "http://localhost:8080/api/v1/orders?color=red" -H "Authorization: Bearer $TOKEN"`. Expected: `400` with `"code":"request.invalid-format"` and `"field":"color"`.
8. Search in the other microservice, with the same syntax. From the repository root, store two stocks, since no endpoint registers them:

   ```bash
   docker compose exec -T inventory-service-db psql -U "$INVENTORY_SERVICE_DB_USER" -d inventory_service \
     -c "INSERT INTO stocks (product_id, product_name, quantity, reserved, created_at, updated_at, version) VALUES
         (gen_random_uuid(), 'Trail backpack', 3, 0, now(), now(), 0), (gen_random_uuid(), 'City backpack', 8, 0, now(), now(), 0)"
   curl -g "http://localhost:8081/api/v1/stocks?productName[contains]=BACKPACK&sort=quantity,desc" -H "Authorization: Bearer $TOKEN"
   ```

   Expected: `INSERT 0 2`, and `City backpack` before `Trail backpack`: the name is compared ignoring case.
9. Filter them by quantity too, `productName[contains]=BACKPACK&quantity[lt]=5`. Expected: only `Trail backpack`. With `quantity[lt]=many`, expected: `400` with `"code":"value.invalid-integer"` and `"field":"quantity[lt]"`.
10. Run the unit tests of the syntax and of the errors (no Docker needed):

    ```bash
    cd shared-kernel
    ./gradlew test --tests '*CriteriaQueryStringTest' --tests '*FilterParameterTest' --tests '*QueryStringBracketsCustomizerTest'
    ```

    Expected: `BUILD SUCCESSFUL`. The report lists cases such as `the two values of between, separated by a comma`, `a comma in the value of another operator, as part of the value` and `an operator in capitals`.
11. Run the end-to-end tests of the search (Docker needed):

    ```bash
    cd order-service
    ./gradlew endToEndTest --tests '*SearchOrdersEndToEndTest'
    ```

    Expected: `BUILD SUCCESSFUL`, with cases such as `filtered, sorted and paged`, `sorted descending, ties by id`, `an unknown parameter` and `a filter with fewer values than its operator needs`.

## JSON types

### Overview

Every value of the APIs has one JSON type, in requests and responses alike. Decimals, amounts included, are JSON strings (`"12.50"`), so that no client that reads numbers as binary floating point (JavaScript, for example) rounds them. Integers, texts and booleans have their own JSON type. A value of another type is rejected with a `400` that names its JSON path, instead of being converted silently: by default, Jackson reads `"2"` as 2, `123` as `"123"`, and truncates a quantity of `1.5` to 1.

```json
{"productId": "…", "productName": "…", "unitPrice": {"amount": "12.50", "currency": "EUR"}, "quantity": 2}
```

### Where it is used

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizer.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizer.java): the JSON types, applied to the mapper that Spring Boot builds.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizerTest.java](../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizerTest.java): one case per rejected conversion.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/JacksonConfigurationIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/JacksonConfigurationIntegrationTest.java): checks that they reach the mapper of the service.

### How it is used

- The rule is set once, in the shared kernel, and registered by its auto-configuration: microservices do not configure Jackson.
- Request and response records declare decimals as `BigDecimal` (`MoneyRequest`, `MoneyResponse`); the shared configuration writes them as strings in plain notation and reads them only from strings.
- Unknown members are ignored, so a client can send a body written for a later version of the API.

### How to verify

1. Run the unit tests of the JSON types (no Docker needed):

   ```bash
   cd shared-kernel
   ./gradlew test --tests '*ApiJsonMapperBuilderCustomizerTest*'
   ```

   Expected: `BUILD SUCCESSFUL`. The report lists `writesADecimalAsAStringInPlainNotation`, `ignoresUnknownMembers` and one rejected case per conversion, such as `a decimal as a number`, `an integer as a string`, `an integer with decimals` and `a text as an integer`.

## Related ADRs

- [ADR-0048: ETags and conditional requests](../adrs/infrastructure/api/rest/0048-etags-and-conditional-requests.md)
- [ADR-0107: Idempotency keys](../adrs/infrastructure/api/rest/0107-idempotency-keys.md)
- [inventory-service ADR-0004: Adjustment ids chosen by the caller](../../inventory-service/docs/adrs/architecture/0004-adjustment-ids-chosen-by-the-caller.md)
- [ADR-0036: Optimistic locking](../adrs/architecture/0036-optimistic-locking.md)
- [ADR-0046: API error responses](../adrs/infrastructure/api/rest/0046-api-error-responses.md)
- [ADR-0047: REST API conventions](../adrs/infrastructure/api/rest/0047-rest-api-conventions.md)
- [ADR-0049: Response assemblers](../adrs/infrastructure/api/rest/0049-response-assemblers.md)
- [ADR-0050: Request DTOs](../adrs/infrastructure/api/rest/0050-request-dtos.md)
- [ADR-0053: JSON types](../adrs/infrastructure/api/rest/0053-json-types.md)
- [ADR-0026: Domain exceptions](../adrs/architecture/0026-domain-exceptions.md)
- [ADR-0070: Domain names in request paths](../adrs/infrastructure/api/rest/0070-domain-names-in-request-paths.md)
- [ADR-0071: Search query string syntax](../adrs/infrastructure/api/rest/0071-search-query-string-syntax.md)
- [ADR-0039: Search criteria](../adrs/architecture/0039-search-criteria.md)
- [ADR-0027: Public names in error messages](../adrs/architecture/0027-public-names-in-error-messages.md)
- [ADR-0017: Shared kernel](../adrs/architecture/0017-shared-kernel.md)
- [ADR-0064: Error ids and logging](../adrs/infrastructure/api/rest/0064-error-ids-and-logging.md)
- [ADR-0068: REST adapter packages](../adrs/infrastructure/api/rest/0068-rest-adapter-packages.md)
- [ADR-0069: One controller per use case](../adrs/infrastructure/api/rest/0069-one-controller-per-use-case.md)
- [ADR-0072: Authentication with access tokens](../adrs/infrastructure/security/oauth2/0072-authentication-with-access-tokens.md)
- [ADR-0109: Partial updates](../adrs/architecture/0109-partial-updates.md)
