# ADR-0001: Separate product search for buyers

## Status

Accepted

## Context

Two kinds of clients search the products of the catalog. Administrators need every product, whatever its status, with its status and dates. Buyers, and the services that act for them, only need the products that can be bought. With a single search, each buyer client would have to filter by status, and one that forgets would show, or sell, a discontinued product.

## Decision

- There are two searches, each with its own use case, white list, endpoint and response:

  | Search         | Use case                  | Endpoint                         | Products         | Response                                  |
  |----------------|---------------------------|----------------------------------|------------------|-------------------------------------------|
  | Administrators | `SearchProducts`          | `GET /api/v1/products`           | In any status    | `ProductResponse`, with status and dates |
  | Buyers         | `SearchAvailableProducts` | `GET /api/v1/available-products` | Only `AVAILABLE` | `AvailableProductResponse`: id, name, description and price |

- The search of the buyers sets the filter by status itself. The status and the dates are not in its white list, so a request that filters or sorts by them is rejected.
- A product that is asked for by its id and is discontinued or does not exist is left out of the page and of its total. It is not an error, and the answer does not tell which of the two it is: the client finds the missing products by comparing the ids.
- Clients that sell products, such as order-service, use the search of the buyers.

## Consequences

- A buyer client cannot get a discontinued product by mistake.
- Each search can change its fields and its response without affecting the clients of the other.
- Each path can have its own permissions. Today both only require an access token, so any authenticated user can call either.
- The fields that both searches share are declared twice, one per white list.

## Examples

### Good: The use case sets the status

```java
criteria.validate(SearchAvailableProductsWhiteList.instance())
        .add(ValidatedFilter.of("status", FilterOperator.EQ, ProductStatus.AVAILABLE));
```

### Good: Several products asked for by their ids

```text
GET /api/v1/available-products?id[in]=<available>&id[in]=<discontinued>   # 200, only the available one
```

### Bad: The buyer client has to remember the filter

```text
GET /api/v1/products?id[in]=<id>&status[eq]=AVAILABLE   # without the status, it sells discontinued products
```

## Real world examples

- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/application/searchavailable/SearchAvailableProducts.java](../../../src/main/java/com/vromero/portfolio/catalog_service/product/application/searchavailable/SearchAvailableProducts.java): the use case of the buyers, which sets the status.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/application/searchavailable/SearchAvailableProductsWhiteList.java](../../../src/main/java/com/vromero/portfolio/catalog_service/product/application/searchavailable/SearchAvailableProductsWhiteList.java): the fields that a buyer can search.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/api/rest/AvailableProductResponse.java](../../../src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/api/rest/AvailableProductResponse.java): what a buyer reads of a product.

## Related ADRs

- [Root ADR-0062: Search field white lists](../../../../docs/adrs/architecture/application/0062-search-field-white-lists.md)
- [Root ADR-0049: Response assemblers](../../../../docs/adrs/infrastructure/api/rest/0049-response-assemblers.md)
- [Root ADR-0071: Search query string syntax](../../../../docs/adrs/infrastructure/api/rest/0071-search-query-string-syntax.md)
