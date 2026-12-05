package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.shared_kernel.domain.Money;
import com.vromero.portfolio.shared_kernel.domain.Numbers;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * Total amount of an order line or of several of them.
 * <p>
 * Invariant: it is always calculated, never created from an amount: the unit price multiplied by the
 * quantity, in the currency of the price, or the sum of other totals in the same currency. So a
 * total that does not match what it was calculated from cannot exist. As a consequence, it is never
 * negative.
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
