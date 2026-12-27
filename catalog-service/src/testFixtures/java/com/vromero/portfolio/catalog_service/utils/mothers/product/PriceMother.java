package com.vromero.portfolio.catalog_service.utils.mothers.product;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

/**
 * Creates {@link Price} instances for tests. Raw amounts and currencies come from the shared
 * {@link MoneyMother}.
 */
public final class PriceMother {

	private PriceMother() {
	}

	/** 19.99 EUR, other than {@link #random()}. */
	public static Price other() {
		return Price.of(new BigDecimal("19.99"), MoneyMother.euro());
	}

	public static Price of(String amount, Currency currency) {
		return Price.of(new BigDecimal(amount), currency);
	}

	/** 12.50 EUR. */
	public static Price random() {
		return Price.of(MoneyMother.validAmount(), MoneyMother.euro());
	}

}
