package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Total amount of an order line or of several of them.
 * <p>
 * Invariant: not negative. New totals are calculated: the unit price multiplied by the quantity, in
 * the currency of the price, or the sum of other totals in the same currency. An existing total can
 * also be rebuilt from its amount (for example, from persistence); whoever holds it checks that it
 * matches what it was calculated from, as {@link Order} does with the total of its lines.
 */
@ValueObjectName(Total.NAME)
public final class Total extends Money {

	private static final String UNIT_PRICE = "unitPrice";
	private static final String QUANTITY = "quantity";
	static final String NAME = "total";

	private Total(BigDecimal amount, Currency currency) {
		super(amount, currency);
	}

	public static Total of(Price unitPrice, Quantity quantity) {
		requireNonNull(ValueUtils.of(UNIT_PRICE, unitPrice));
		requireNonNull(ValueUtils.of(QUANTITY, quantity));
		BigDecimal amount = unitPrice.amount().multiply(BigDecimal.valueOf(quantity.value()));
		return new Total(amount, unitPrice.currency());
	}

	/**
	 * An existing total, rebuilt from its amount and currency (for example, from persistence). It is
	 * not checked against what it was calculated from: the holder of the total does it.
	 */
	public static Total of(BigDecimal amount, Currency currency) {
		return new Total(amount, currency);
	}

	/**
	 * The sum of this total and the other one.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.CurrencyMismatchException if the other total
	 * is in another currency
	 */
	public Total add(Total other) {
		requireNonNull(ValueUtils.of(NAME, other));
		requireSameCurrencyAs(other);
		return new Total(amount().add(other.amount()), currency());
	}

	@Override
	protected void validate() {
		Numbers.requireNotNegative(this);
	}

}
