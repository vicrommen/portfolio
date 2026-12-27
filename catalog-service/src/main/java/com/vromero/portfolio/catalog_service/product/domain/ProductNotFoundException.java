package com.vromero.portfolio.catalog_service.product.domain;

import com.vromero.portfolio.shared_kernel.domain.NotFoundException;

/**
 * Raised when an operation refers to a product that does not exist.
 */
public class ProductNotFoundException extends NotFoundException {

	public static final String CODE = "product.not-found";

	public ProductNotFoundException(ProductId id) {
		super(CODE, "product " + id + " does not exist");
	}

}
