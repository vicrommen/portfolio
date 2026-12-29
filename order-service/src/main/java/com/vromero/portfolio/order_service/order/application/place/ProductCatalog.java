package com.vromero.portfolio.order_service.order.application.place;

import java.util.List;
import java.util.Set;

import com.vromero.portfolio.order_service.order.domain.line.ProductId;

/**
 * Port to the catalog of products, the source of truth of their names and prices. Only placing an order
 * needs it, so it is a port of the use case, not of the domain (ADR-0014). Implemented in infrastructure.
 */
public interface ProductCatalog {

	/**
	 * The products with the given ids that can be bought now, all of them asked for in a single
	 * communication, in no particular order. A product that is not available, or does not exist, is left
	 * out: the caller finds the missing ones by comparing the ids. Without ids, there are no products.
	 *
	 * @param ids at most 100, the most that the catalog accepts at once
	 * @throws ProductCatalogUnavailableException if the catalog cannot answer now
	 */
	List<CatalogProduct> findAvailable(Set<ProductId> ids);

}
