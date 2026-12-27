package com.vromero.portfolio.catalog_service.product.domain.price;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * Current price of one unit of a product.
 * <p>
 * Invariant: above zero: nothing in the catalog is free. The rules of every amount come from
 * {@link Money}.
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
		Numbers.requireNotZero(this);
	}

}
