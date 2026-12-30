package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Number of units of a product that can be taken from its stock: those in stock that are not reserved. It is
 * always calculated from both, never given.
 * <p>
 * Invariant: at least zero.
 */
@ValueObjectName("available")
public final class AvailableQuantity extends Value<Integer> {

	private static final int MINIMUM = 0;

	private AvailableQuantity(Integer value) {
		super(value);
	}

	/**
	 * The units in stock without the reserved ones.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if there are more units reserved
	 * than in stock
	 */
	public static AvailableQuantity of(Quantity quantity, ReservedQuantity reserved) {
		return new AvailableQuantity(quantity.value() - reserved.value());
	}

	/** Whether there are enough units for the given change: always if they enter. */
	public boolean covers(QuantityChange change) {
		return (long) value() + change.value() >= MINIMUM;
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireAtLeast(this, MINIMUM);
	}

}
