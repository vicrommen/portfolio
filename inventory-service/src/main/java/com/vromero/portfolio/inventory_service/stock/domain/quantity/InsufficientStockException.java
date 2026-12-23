package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;

/**
 * Raised when more units leave the stock of a product than it has. Carries the units available and
 * the rejected change, so that callers can read them without parsing the message.
 */
public class InsufficientStockException extends BusinessRuleViolationException {

	public static final String CODE = "stock.insufficient";

	private final Quantity available;
	private final QuantityChange change;

	public InsufficientStockException(Quantity available, QuantityChange change) {
		super(CODE, "stock of " + available + " units cannot be changed by " + change);
		this.available = available;
		this.change = change;
	}

	/** The units in stock, which are not enough. */
	public Quantity available() {
		return available;
	}

	/** The rejected change. */
	public QuantityChange change() {
		return change;
	}

}
