package com.vromero.portfolio.shared_kernel.domain.number;

import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.money.Money;

/**
 * Validations for numeric values and amounts, shared by every microservice. They read the name and
 * the number from the value itself.
 */
public final class Numbers {

	private Numbers() {
	}

	/**
	 * Rejects the amount if it is below zero, reading its name and amount from the amount itself.
	 *
	 * @throws NegativeValueException if the amount is negative
	 */
	public static void requireNotNegative(Money money) {
		if (money.amount().signum() < 0) {
			throw new NegativeValueException(money.name(), money.amount());
		}
	}

	/**
	 * Rejects the value if its number is below zero, reading its name and number from the value
	 * itself.
	 *
	 * @throws NegativeValueException if the number is negative
	 */
	public static void requireNotNegative(Value<Long> value) {
		if (value.value() < 0) {
			throw new NegativeValueException(value.name(), value.value());
		}
	}

	/**
	 * Rejects the value if its number is below the minimum.
	 *
	 * @throws ValueTooSmallException if the number is below the minimum
	 */
	public static void requireAtLeast(Value<Integer> value, int minimum) {
		if (value.value() < minimum) {
			throw new ValueTooSmallException(value.name(), minimum, value.value());
		}
	}

	/**
	 * Rejects the amount if it is zero, reading its name and amount from the amount itself.
	 *
	 * @throws ZeroValueException if the amount is zero
	 */
	public static void requireNotZero(Money money) {
		if (money.amount().signum() == 0) {
			throw new ZeroValueException(money.name());
		}
	}

	/**
	 * Rejects the value if its number is zero, reading its name and number from the value itself.
	 *
	 * @throws ZeroValueException if the number is zero
	 */
	public static void requireNotZero(Value<Integer> value) {
		if (value.value() == 0) {
			throw new ZeroValueException(value.name());
		}
	}

}
