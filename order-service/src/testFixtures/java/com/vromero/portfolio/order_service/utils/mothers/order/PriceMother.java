package com.vromero.portfolio.order_service.utils.mothers.order;

import java.math.BigDecimal;

import com.vromero.portfolio.order_service.order.domain.line.Price;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

/**
 * Creates {@link Price} instances for tests. Raw amounts and currencies come from the shared
 * {@link MoneyMother}.
 */
public final class PriceMother {

	private PriceMother() {
	}

	/** 12.50 EUR. */
	public static Price random() {
		return Price.of(MoneyMother.validAmount(), MoneyMother.euro());
	}

	public static Price inEuros(String amount) {
		return Price.of(new BigDecimal(amount), MoneyMother.euro());
	}

	public static Price free() {
		return Price.of(MoneyMother.zero(), MoneyMother.euro());
	}

	public static Price inYen(String amount) {
		return Price.of(new BigDecimal(amount), MoneyMother.yen());
	}

}
