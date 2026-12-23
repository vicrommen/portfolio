package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Number of units of a product in stock.
 * <p>
 * Invariant: not below zero. Zero means that the product is out of stock.
 */
@ValueObjectName("quantity")
public final class Quantity extends Value<Integer> {

	private static final int MINIMUM = 0;
	private static final String CHANGE = "change";

	private Quantity(Integer value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static Quantity of(Integer value) {
		return ValueUtils.ofNullable(value, Quantity::new);
	}

	/** No units: the product is out of stock. */
	public static Quantity zero() {
		return new Quantity(MINIMUM);
	}

	/** Whether there are enough units for the given change: always if they enter. */
	public boolean covers(QuantityChange change) {
		return (long) value() + change.value() >= MINIMUM;
	}

	/**
	 * This quantity after the given change: more units if they enter, fewer if they leave.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the change is missing, or if
	 * this quantity does not cover it, since there cannot be less than zero units
	 */
	public Quantity apply(QuantityChange change) {
		Validations.requireNonNull(ValueUtils.of(CHANGE, change));
		return new Quantity(Math.addExact(value(), change.value()));
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireAtLeast(this, MINIMUM);
	}

}
