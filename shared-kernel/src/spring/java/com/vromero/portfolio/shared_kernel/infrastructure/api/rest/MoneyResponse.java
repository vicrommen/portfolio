package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.money.Money;

/**
 * An amount in a currency, as answered by a REST API: {@code {"amount": "12.50", "currency": "EUR"}}.
 * <p>
 * The amount is a string with exactly the decimals of the currency, never a JSON number, so that
 * clients that read numbers as binary floating point (JavaScript, for example) do not round it. The
 * currency is its ISO 4217 code.
 */
public record MoneyResponse(String amount, String currency) {

	/** The response of any amount: a price, a total... */
	public static MoneyResponse of(Money money) {
		Objects.requireNonNull(money, "money must not be null");
		return new MoneyResponse(money.amount().toPlainString(), money.currency().getCurrencyCode());
	}

}
