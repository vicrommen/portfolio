package com.vromero.portfolio.inventory_service.adjustment.domain;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.AvailableQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when more units leave the stock of a product than it has available.
 */
public class InsufficientStockException extends BusinessRuleViolationException {

	public static final String CODE = "stock.insufficient";

	public InsufficientStockException(ProductId productId, AvailableQuantity available, QuantityChange change) {
		super(CODE, "stock of product " + productId + " has " + available + " units, so it cannot be changed by " + change);
	}

}
