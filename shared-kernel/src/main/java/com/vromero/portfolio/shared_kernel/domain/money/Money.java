package com.vromero.portfolio.shared_kernel.domain.money;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectNames;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * Base class of monetary value objects: an amount in a currency.
 * <p>
 * Invariants: the amount and the currency are mandatory, and the amount has at most as many decimals
 * as the currency uses (two for EUR, none for JPY). Amounts are never rounded: an amount with more
 * decimals is rejected. The amount is stored with exactly the decimals of the currency, so
 * {@code 10.0 EUR} and {@code 10.00 EUR} are the same amount.
 * <p>
 * Subclasses add their own rules in {@link #validate()} and declare their public name with
 * {@link ValueObjectName}; the parts are named after it ({@code price.amount}, {@code price.currency}).
 * Two amounts are equal only if they are of the same concrete type and have the same amount and
 * currency, so a price is never equal to a total.
 */
public abstract class Money {

	private final BigDecimal amount;
	private final Currency currency;

	protected Money(BigDecimal amount, Currency currency) {
		Validations.requireNonNull(ValueUtils.of(name() + ".amount", amount));
		this.currency = Validations.requireNonNull(ValueUtils.of(name() + ".currency", currency));
		this.amount = withDecimalsOf(currency, amount);
		validate();
	}

	/**
	 * Checks the rules of the subclass, reading the amount through {@link #amount()}. It is called
	 * from this constructor, before the subclass constructor runs: it must only use constants.
	 */
	protected void validate() {
		// No rules of its own beyond those of every amount.
	}

	public final BigDecimal amount() {
		return amount;
	}

	public final Currency currency() {
		return currency;
	}

	/**
	 * Rejects the other amount if it is not in the currency of this one. Operations that combine two
	 * amounts (for example, adding them) call it, so amounts in different currencies are never mixed.
	 *
	 * @throws CurrencyMismatchException if the currencies differ
	 */
	protected final void requireSameCurrencyAs(Money other) {
		if (!currency.equals(other.currency)) {
			throw new CurrencyMismatchException(name(), currency, other.currency);
		}
	}

	/** Public name of the value object, from its {@link ValueObjectName} annotation. */
	public String name() {
		return ValueObjectNames.of(getClass());
	}

	private BigDecimal withDecimalsOf(Currency currency, BigDecimal amount) {
		int decimals = Math.max(currency.getDefaultFractionDigits(), 0);
		if (amount.stripTrailingZeros().scale() > decimals) {
			throw new TooManyDecimalsException(name(), decimals, currency, amount);
		}
		return amount.setScale(decimals);
	}

	@Override
	public final boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (other == null || getClass() != other.getClass()) {
			return false;
		}
		Money money = (Money) other;
		return amount.equals(money.amount) && currency.equals(money.currency);
	}

	@Override
	public final int hashCode() {
		return Objects.hash(getClass(), amount, currency);
	}

	@Override
	public final String toString() {
		return amount.toPlainString() + " " + currency.getCurrencyCode();
	}

}
