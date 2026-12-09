package com.vromero.portfolio.order_service.order.domain.line;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Number of units of a product in an order line.
 * <p>
 * Invariant: at least one. There is no maximum: the available stock is checked when the order is
 * processed.
 */
@ValueObjectName(Quantity.NAME)
public final class Quantity extends Value<Integer> {

	static final String NAME = "quantity";
	private static final int MINIMUM = 1;

	private Quantity(Integer value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static Quantity of(Integer value) {
		return ValueUtils.ofNullable(value, Quantity::new);
	}

	/** The sum of this quantity and the other one. */
	public Quantity add(Quantity other) {
		Validations.requireNonNull(ValueUtils.of(NAME, other));
		return new Quantity(Math.addExact(value(), other.value()));
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireAtLeast(this, MINIMUM);
	}

}
