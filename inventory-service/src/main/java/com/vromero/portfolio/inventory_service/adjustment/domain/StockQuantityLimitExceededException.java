package com.vromero.portfolio.inventory_service.adjustment.domain;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when more units enter the stock of a product than it can hold: a quantity has a maximum.
 */
public class StockQuantityLimitExceededException extends BusinessRuleViolationException {

	public static final String CODE = "stock.quantity-limit-exceeded";

	public StockQuantityLimitExceededException(ProductId productId, Quantity available, QuantityChange change) {
		super(CODE, "stock of product " + productId + " has " + available + " units, so it cannot be changed by "
				+ change + ": the maximum is " + Quantity.MAXIMUM);
	}

}
