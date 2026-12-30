package com.vromero.portfolio.inventory_service.stock.domain.quantity;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Number of units of a product that are in stock but set apart, so nobody else can take them.
 * <p>
 * Invariant: at least zero. That they are not more than the units in stock is checked by
 * {@link #validateNotAbove}, which the stock calls.
 */
@ValueObjectName("reserved")
public final class ReservedQuantity extends Value<Integer> {

	private static final int MINIMUM = 0;

	private ReservedQuantity(Integer value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static ReservedQuantity of(Integer value) {
		return ValueUtils.ofNullable(value, ReservedQuantity::new);
	}

	/** No units reserved: all of those in stock are available. */
	public static ReservedQuantity zero() {
		return new ReservedQuantity(MINIMUM);
	}

	/**
	 * Rejects these units if they are more than those in stock. The stock calls it whenever it holds both, so
	 * the rule and its message are defined only here.
	 */
	public void validateNotAbove(Quantity quantity) {
		if (value() > quantity.value()) {
			throw new ReservedAboveQuantityException(this, quantity);
		}
	}

	/**
	 * The units reserved once those of the given exit are reserved too. The caller checks first that they are
	 * available, so the result is never more than the units in stock.
	 */
	public ReservedQuantity reserve(QuantityChange exit) {
		return new ReservedQuantity(Math.subtractExact(value(), exit.value()));
	}

	/**
	 * The units reserved once those of the given exit no longer are.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the exit has more units than the
	 * reserved ones
	 */
	public ReservedQuantity release(QuantityChange exit) {
		return new ReservedQuantity(Math.addExact(value(), exit.value()));
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Numbers.requireAtLeast(this, MINIMUM);
	}

}
