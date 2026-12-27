package com.vromero.portfolio.catalog_service.product.domain.event;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/**
 * Event emitted by the {@link Product} aggregate. Each event is a record with its own data; the
 * interface is sealed, so a {@code switch} over the events of a product is exhaustive.
 */
public sealed interface ProductEvent extends DomainEvent
		permits ProductCreated, ProductUpdated, ProductDiscontinued, ProductEnabled {

	/** The product the event is about. */
	ProductId productId();

}
