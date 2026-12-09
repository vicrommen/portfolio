package com.vromero.portfolio.order_service.order.domain.line;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Price of one unit of a product, as it was when the order was placed.
 * <p>
 * Invariant: not negative; zero is allowed (for example, a gift). The rules of every amount come
 * from {@link Money}.
 */
@ValueObjectName("price")
public final class Price extends Money {

	private Price(BigDecimal amount, Currency currency) {
		super(amount, currency);
	}

	public static Price of(BigDecimal amount, Currency currency) {
		return new Price(amount, currency);
	}

	@Override
	protected void validate() {
		Numbers.requireNotNegative(this);
	}

}
