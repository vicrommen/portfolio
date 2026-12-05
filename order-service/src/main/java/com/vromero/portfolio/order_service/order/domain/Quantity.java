package com.vromero.portfolio.order_service.order.domain;

import com.vromero.portfolio.shared_kernel.domain.Numbers;
import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;

/**
 * Number of units of a product in an order line.
 * <p>
 * Invariant: at least one. There is no maximum: the available stock is checked when the order is
 * processed.
 */
@ValueObjectName("quantity")
public final class Quantity extends Value<Integer> {

	private static final int MINIMUM = 1;

	private Quantity(Integer value) {
		super(value);
	}

	public static Quantity of(Integer value) {
		return new Quantity(value);
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireAtLeast(this, MINIMUM);
	}

}
