package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Number of units of a product in stock.
 * <p>
 * Invariant: between zero, when the product is out of stock, and {@link #MAXIMUM}, which the type of its
 * value already guarantees.
 */
@ValueObjectName("quantity")
public final class Quantity extends Value<Integer> {

	/** The most units that a stock can hold. */
	public static final int MAXIMUM = Integer.MAX_VALUE;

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

	/** Whether the units after the given change would be more than {@link #MAXIMUM}. */
	public boolean isExceededBy(QuantityChange change) {
		return (long) value() + change.value() > MAXIMUM;
	}

	/**
	 * This quantity after the given change: more units if they enter, fewer if they leave. The caller
	 * checks first that the change does not exceed the maximum ({@link #isExceededBy}).
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the change is missing, or if
	 * this quantity does not cover it, since there cannot be less than zero units
	 */
	public Quantity apply(QuantityChange change) {
		Validations.requireNonNull(ValueUtils.of(CHANGE, change));
		return new Quantity(Math.addExact(value(), change.value()));
	}

	/**
	 * This quantity without the units reserved, which are never more than it has.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if there are more units reserved
	 */
	public Quantity without(ReservedQuantity reserved) {
		return new Quantity(value() - reserved.value());
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireAtLeast(this, MINIMUM);
	}

}
