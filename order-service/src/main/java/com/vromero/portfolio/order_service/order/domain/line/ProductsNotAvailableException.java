package com.vromero.portfolio.order_service.order.domain.line;

import java.util.Collection;
import java.util.stream.Collectors;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when an order is placed with products that cannot be bought: they are not available now, or do not
 * exist. Its message names all of them, so that the customer can remove them at once.
 */
public class ProductsNotAvailableException extends BusinessRuleViolationException {

	public static final String CODE = "order.products-not-available";

	public ProductsNotAvailableException(Collection<ProductId> productIds) {
		super(CODE, "order cannot be placed with products that are not available: "
				+ productIds.stream().map(ProductId::toString).collect(Collectors.joining(", ")));
	}

}
