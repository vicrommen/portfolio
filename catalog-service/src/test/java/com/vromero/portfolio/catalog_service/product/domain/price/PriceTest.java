package com.vromero.portfolio.catalog_service.product.domain.price;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.PriceAssertions.assertEquals;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.PriceAssertions.assertHasAmount;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.PriceAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.PriceAssertions.assertRejectedAsNullAmount;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.PriceAssertions.assertRejectedAsNullCurrency;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.PriceAssertions.assertRejectedAsTooManyDecimals;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.PriceAssertions.assertRejectedAsZero;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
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
	void acceptsTheSmallestAmountAboveZero() {
		// When a Price is created from one cent
		Price price = Price.of(new BigDecimal("0.01"), MoneyMother.euro());

		// Then it holds that amount
		assertHasAmount("0.01", MoneyMother.euro(), price);
	}

	@Test
	void rejectsZero() {
		// When a Price is created from zero
		// Then it is rejected
		assertRejectedAsZero(() -> Price.of(MoneyMother.zero(), MoneyMother.euro()));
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

	@Test
	void withAnotherAmountKeepsTheCurrency() {
		// Given a price of 50 euros
		Price price = PriceMother.of("50.00", MoneyMother.euro());

		// When only its amount changes
		Price changed = price.with(Optional.of(new BigDecimal("60.00")), Optional.empty());

		// Then it is the new amount, still in euros
		assertHasAmount("60.00", MoneyMother.euro(), changed);
	}

	@Test
	void withAnotherCurrencyKeepsTheAmountWithoutConvertingIt() {
		// Given a price of 50 euros
		Price price = PriceMother.of("50.00", MoneyMother.euro());

		// When only its currency changes
		Price changed = price.with(Optional.empty(), Optional.of(MoneyMother.yen()));

		// Then it is the same amount in the new currency, with the decimals that currency uses
		assertHasAmount("50", MoneyMother.yen(), changed);
	}

	@Test
	void withAnotherAmountAndCurrencyChangesBoth() {
		// Given a price in euros
		Price price = PriceMother.of("50.00", MoneyMother.euro());

		// When its amount and its currency change
		Price changed = price.with(Optional.of(new BigDecimal("8000")), Optional.of(MoneyMother.yen()));

		// Then it has both
		assertHasAmount("8000", MoneyMother.yen(), changed);
	}

	@Test
	void withNothingNewIsTheSamePrice() {
		// Given a price
		Price price = PriceMother.random();

		// When neither its amount nor its currency change
		Price unchanged = price.with(Optional.empty(), Optional.empty());

		// Then it is an equal price
		assertEquals(price, unchanged);
	}

	@Test
	void rejectsACurrencyThatDoesNotAllowTheDecimalsOfTheAmount() {
		// Given a price of 12.50 euros
		Price price = PriceMother.of("12.50", MoneyMother.euro());

		// When its currency changes to one without decimals
		// Then it is rejected instead of rounded
		assertRejectedAsTooManyDecimals(0, MoneyMother.yen(), price.amount(),
				() -> price.with(Optional.empty(), Optional.of(MoneyMother.yen())));
	}

	@Test
	void rejectsAnotherAmountOfZero() {
		// Given a price
		Price price = PriceMother.random();

		// When its amount changes to zero
		// Then it is rejected
		assertRejectedAsZero(() -> price.with(Optional.of(MoneyMother.zero()), Optional.empty()));
	}

}
