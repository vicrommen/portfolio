package com.vromero.portfolio.order_service.order.infrastructure.catalog.rest;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.application.place.CatalogProducts;
import com.vromero.portfolio.order_service.order.application.place.ProductCatalog;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;

/**
 * Adapter of the {@link ProductCatalog} port over the REST API of catalog-service: the search of the
 * products that can be bought, {@code GET /api/v1/available-products}, filtered by their ids. How the
 * communication is done, and what its failures mean, belongs to {@link CatalogServiceClient}.
 */
@Component
class RestProductCatalog implements ProductCatalog {

	private static final String AVAILABLE_PRODUCTS = "/api/v1/available-products";

	private final CatalogServiceClient catalogService;

	RestProductCatalog(CatalogServiceClient catalogService) {
		this.catalogService = catalogService;
	}

	@Override
	public CatalogProducts findAvailable(Set<ProductId> ids) {
		// Without a filter by id, the catalog would answer any product.
		if (ids.isEmpty()) {
			return new CatalogProducts(List.of());
		}
		return request(ids).toCatalogProducts();
	}

	private AvailableProductsResponse request(Set<ProductId> ids) {
		// The path is given apart from the query, so that the metrics of the client are tagged with it and
		// not with the ids. The page has room for every product.
		return catalogService.call(client -> client.get()
				.uri(AVAILABLE_PRODUCTS, uri -> uri
						.queryParam("id[in]", ids.stream().map(ProductId::value).toList())
						.queryParam("size", ids.size())
						.build())
				.retrieve()
				.body(AvailableProductsResponse.class));
	}

}
