package com.vromero.portfolio.shared_kernel.utils.assertions.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * Reusable assertions for {@link MoneyResponse}.
 */
public final class MoneyResponseAssertions {

	private MoneyResponseAssertions() {
	}

	/**
	 * The response represents the amount: the same amount, written with the decimals of its currency,
	 * and the ISO 4217 code of the currency.
	 */
	public static void assertRepresents(Money expected, MoneyResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.amount()).isEqualTo(expected.amount().toPlainString());
		assertThat(actual.currency()).isEqualTo(expected.currency().getCurrencyCode());
	}

}
