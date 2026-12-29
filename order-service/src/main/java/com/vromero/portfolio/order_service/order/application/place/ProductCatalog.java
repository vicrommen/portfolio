package com.vromero.portfolio.order_service.order.application.place;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.vromero.portfolio.order_service.order.domain.line.ProductId;

/**
 * Port to the catalog of products, the source of truth of their names and prices. Only placing an order
 * needs it, so it is a port of the use case, not of the domain (ADR-0014). Implemented in infrastructure.
 * <p>
 * It is asynchronous: its answer depends on something outside this service, and the caller decides when to
 * wait for it.
 */
public interface ProductCatalog {

	/**
	 * The products with the given ids that can be bought now, all of them asked for in a single
	 * communication, in no particular order. A product that is not available, or does not exist, is left
	 * out: {@link CatalogProducts#toOrderLines} finds the missing ones. Without ids, there are no products.
	 *
	 * @param ids at most 100, the most that the catalog accepts at once
	 * @return the products, or a {@link ProductCatalogUnavailableException} if the catalog cannot answer now
	 */
	CompletableFuture<CatalogProducts> findAvailable(Set<ProductId> ids);

}
