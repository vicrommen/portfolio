package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Units that enter or leave the stock of a product: positive when they enter, negative when they
 * leave.
 * <p>
 * Invariant: not zero, which would change nothing.
 */
@ValueObjectName("change")
public final class QuantityChange extends Value<Integer> {

	private QuantityChange(Integer value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static QuantityChange of(Integer value) {
		return ValueUtils.ofNullable(value, QuantityChange::new);
	}

	/** Whether the units leave the stock. */
	public boolean isExit() {
		return value() < 0;
	}

	/** The change that undoes this one: the same units in the other direction. */
	public QuantityChange reversed() {
		return new QuantityChange(Math.negateExact(value()));
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireNotZero(this);
	}

}
