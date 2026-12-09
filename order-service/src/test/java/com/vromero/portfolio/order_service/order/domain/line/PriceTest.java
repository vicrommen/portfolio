package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.order_service.utils.assertions.order.PriceAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.PriceAssertions.assertHasAmount;
import static com.vromero.portfolio.order_service.utils.assertions.order.PriceAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.order_service.utils.assertions.order.PriceAssertions.assertRejectedAsNullAmount;
import static com.vromero.portfolio.order_service.utils.assertions.order.PriceAssertions.assertRejectedAsNullCurrency;
import static com.vromero.portfolio.order_service.utils.assertions.order.PriceAssertions.assertRejectedAsTooManyDecimals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

class PriceTest {

	@Test
	void createsFromAmountAndCurrency() {
		// When a Price is created from a valid amount in euros
		Price price = Price.of(MoneyMother.validAmount(), MoneyMother.euro());

		// Then it holds that amount and currency
		assertHasAmount("12.50", MoneyMother.euro(), price);
	}

	@Test
	void acceptsZero() {
		// When a Price is created from zero
		Price price = Price.of(MoneyMother.zero(), MoneyMother.euro());

		// Then it is free
		assertHasAmount("0.00", MoneyMother.euro(), price);
	}

	@Test
	void isEqualWhenAmountAndCurrencyAreEqual() {
		// Given an existing Price
		Price price = PriceMother.random();

		// When another Price is created with the same amount and currency
		Price sameValue = Price.of(price.amount(), price.currency());

		// Then both are equal
		assertEquals(price, sameValue);
	}

	@Test
	void rejectsNegativeAmount() {
		// Given a negative amount
		BigDecimal amount = MoneyMother.negativeAmount();

		// When a Price is created from it
		// Then it is rejected as negative
		assertRejectedAsNegative(amount, () -> Price.of(amount, MoneyMother.euro()));
	}

	@Test
	void rejectsMoreDecimalsThanTheCurrencyUses() {
		// Given an amount with three decimals
		BigDecimal amount = MoneyMother.amountWithTooManyDecimalsForEuro();

		// When a Price in euros is created from it
		// Then it is rejected instead of rounded
		assertRejectedAsTooManyDecimals(2, MoneyMother.euro(), amount, () -> Price.of(amount, MoneyMother.euro()));
	}

	@Test
	void rejectsNullAmount() {
		// When a Price is created without an amount
		// Then it is rejected as null
		assertRejectedAsNullAmount(() -> Price.of(null, MoneyMother.euro()));
	}

	@Test
	void rejectsNullCurrency() {
		// When a Price is created without a currency
		// Then it is rejected as null
		assertRejectedAsNullCurrency(() -> Price.of(MoneyMother.validAmount(), null));
	}

}
