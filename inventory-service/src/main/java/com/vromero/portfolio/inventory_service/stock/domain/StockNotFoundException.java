package com.vromero.portfolio.inventory_service.stock.domain;

import java.util.Collection;
import java.util.stream.Collectors;

import com.vromero.portfolio.shared_kernel.domain.NotFoundException;

/**
 * Raised when an operation refers to products that have no stock. The message names all of them.
 */
public class StockNotFoundException extends NotFoundException {

	public static final String CODE = "stock.not-found";

	public StockNotFoundException(Collection<ProductId> productIds) {
		super(CODE, "stock does not exist for products: "
				+ productIds.stream().map(ProductId::toString).collect(Collectors.joining(", ")));
	}

}
