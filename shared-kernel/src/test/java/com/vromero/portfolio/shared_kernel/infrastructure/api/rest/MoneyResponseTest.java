package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Currency;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

class MoneyResponseTest {

	@Test
	void hasTheAmountWithTheDecimalsOfItsCurrencyAndTheCodeOfTheCurrency() {
		// Given an amount in euros written with fewer decimals than the euro uses
		Money money = new SampleAmount(MoneyMother.validAmountWithFewerDecimals(), MoneyMother.euro());

		// When its response is built
		MoneyResponse response = MoneyResponse.of(money);

		// Then the amount has the two decimals of the euro, and the currency is its code
		assertThat(response).isEqualTo(new MoneyResponse(new BigDecimal("12.50"), "EUR"));
	}

	@Test
	void hasNoDecimalsForACurrencyWithoutThem() {
		// Given an amount in yen
		Money money = new SampleAmount(new BigDecimal("1500"), MoneyMother.yen());

		// When its response is built
		MoneyResponse response = MoneyResponse.of(money);

		// Then the amount has no decimals
		assertThat(response).isEqualTo(new MoneyResponse(new BigDecimal("1500"), "JPY"));
	}

	@ValueObjectName("sampleAmount")
	private static final class SampleAmount extends Money {

		SampleAmount(BigDecimal amount, Currency currency) {
			super(amount, currency);
		}

	}

}
