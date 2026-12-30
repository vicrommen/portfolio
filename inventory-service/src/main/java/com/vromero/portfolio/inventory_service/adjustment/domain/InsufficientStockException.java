package com.vromero.portfolio.inventory_service.adjustment.domain;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.AvailableQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when more units leave the stock of a product than it has available. Carries the product, the units
 * available and the rejected change, so that callers can read them without parsing the message.
 */
public class InsufficientStockException extends BusinessRuleViolationException {

	public static final String CODE = "stock.insufficient";

	private final ProductId productId;
	private final AvailableQuantity available;
	private final QuantityChange change;

	public InsufficientStockException(ProductId productId, AvailableQuantity available, QuantityChange change) {
		super(CODE, "stock of product " + productId + " has " + available + " units, so it cannot be changed by " + change);
		this.productId = productId;
		this.available = available;
		this.change = change;
	}

	/** The product without enough units. */
	public ProductId productId() {
		return productId;
	}

	/** The units in stock that are not reserved, which are not enough. */
	public AvailableQuantity available() {
		return available;
	}

	/** The rejected change. */
	public QuantityChange change() {
		return change;
	}

}
