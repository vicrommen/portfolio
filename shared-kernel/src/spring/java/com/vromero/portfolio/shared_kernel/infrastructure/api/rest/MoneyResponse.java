package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.math.BigDecimal;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.money.Money;

/**
 * An amount in a currency, as answered by a REST API: {@code {"amount": "12.50", "currency": "EUR"}}.
 * <p>
 * The amount has exactly the decimals of the currency and, like every decimal of the API, is written as a
 * JSON string (ADR-0053). The currency is its ISO 4217 code.
 */
public record MoneyResponse(BigDecimal amount, String currency) {

	/** The response of any amount: a price, a total... */
	public static MoneyResponse of(Money money) {
		Objects.requireNonNull(money, "money must not be null");
		return new MoneyResponse(money.amount(), money.currency().getCurrencyCode());
	}

}
