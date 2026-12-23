package com.vromero.portfolio.inventory_service.stock.domain;

import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when the stock of a product is registered again with another product name.
 */
public class StockAlreadyRegisteredException extends BusinessRuleViolationException {

	public static final String CODE = "stock.already-registered";

	public StockAlreadyRegisteredException(ProductId productId, ProductName registered, ProductName requested) {
		super(CODE, "stock of product " + productId + " is already registered with the name '" + registered
				+ "', so it cannot be registered with the name '" + requested + "'");
	}

}
