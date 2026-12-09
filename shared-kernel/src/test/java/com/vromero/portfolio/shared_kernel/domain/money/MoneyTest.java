package com.vromero.portfolio.shared_kernel.domain.money;

import static com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions.assertHasAmount;
import static com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions.assertNotEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions.assertRejectedAsCurrencyMismatch;
import static com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions.assertRejectedAsNullAmount;
import static com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions.assertRejectedAsNullCurrency;
import static com.vromero.portfolio.shared_kernel.utils.assertions.MoneyAssertions.assertRejectedAsTooManyDecimals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions.assertRejectedAsNegative;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.math.BigDecimal;
import java.util.Currency;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

/**
 * Tests the behaviour every amount inherits from {@link Money}, through two minimal subclasses.
 */
class MoneyTest {

	@Test
	void holdsTheAmountWithTheDecimalsOfItsCurrency() {
		// Given an amount with fewer decimals than the euro uses
		BigDecimal amount = MoneyMother.validAmountWithFewerDecimals();

		// When an amount in euros is created from it
		FirstAmount money = new FirstAmount(amount, MoneyMother.euro());

		// Then it holds the amount with two decimals
		assertHasAmount("12.50", MoneyMother.euro(), money);
	}

	@Test
	void holdsAmountsWithoutDecimalsForCurrenciesWithoutThem() {
		// When an amount in yen is created
		FirstAmount money = new FirstAmount(new BigDecimal("100"), MoneyMother.yen());

		// Then it holds the amount without decimals
		assertHasAmount("100", MoneyMother.yen(), money);
	}

	@Test
	void isEqualRegardlessOfTrailingZeros() {
		// When two amounts are created from the same number written with different decimals
		FirstAmount first = new FirstAmount(MoneyMother.validAmount(), MoneyMother.euro());
		FirstAmount second = new FirstAmount(MoneyMother.validAmountWithFewerDecimals(), MoneyMother.euro());

		// Then both are equal
		assertEquals(first, second);
	}

	@Test
	void isNotEqualInAnotherCurrency() {
		// When two amounts with the same number are created in different currencies
		FirstAmount euros = new FirstAmount(new BigDecimal("100"), MoneyMother.euro());
		FirstAmount yen = new FirstAmount(new BigDecimal("100"), MoneyMother.yen());

		// Then they are not equal
		assertNotEquals(euros, yen);
	}

	@Test
	void isNotEqualToAnotherAmountTypeWithTheSameAmount() {
		// When two amounts of different types are created from the same amount and currency
		FirstAmount first = new FirstAmount(MoneyMother.validAmount(), MoneyMother.euro());
		SecondAmount second = new SecondAmount(MoneyMother.validAmount(), MoneyMother.euro());

		// Then they are not equal
		assertNotEquals(first, second);
	}

	@Test
	void rejectsMoreDecimalsThanTheCurrencyUses() {
		// Given an amount with three decimals
		BigDecimal amount = MoneyMother.amountWithTooManyDecimalsForEuro();

		// When an amount in euros is created from it
		// Then it is rejected instead of rounded
		assertRejectedAsTooManyDecimals("firstAmount", 2, MoneyMother.euro(), amount,
				() -> new FirstAmount(amount, MoneyMother.euro()));
	}

	@Test
	void rejectsDecimalsForCurrenciesWithoutThem() {
		// Given an amount with one decimal
		BigDecimal amount = MoneyMother.amountWithTooManyDecimalsForYen();

		// When an amount in yen is created from it
		// Then it is rejected instead of rounded
		assertRejectedAsTooManyDecimals("firstAmount", 0, MoneyMother.yen(), amount,
				() -> new FirstAmount(amount, MoneyMother.yen()));
	}

	@Test
	void rejectsNullAmount() {
		// When an amount is created without a number
		// Then it is rejected, named after the amount
		assertRejectedAsNullAmount("firstAmount", () -> new FirstAmount(null, MoneyMother.euro()));
	}

	@Test
	void rejectsNullCurrency() {
		// When an amount is created without a currency
		// Then it is rejected, named after the amount
		assertRejectedAsNullCurrency("firstAmount", () -> new FirstAmount(MoneyMother.validAmount(), null));
	}

	@Test
	void appliesTheRulesOfTheSubclass() {
		// Given a negative amount
		BigDecimal amount = MoneyMother.negativeAmount();

		// When an amount whose subclass rejects negatives is created from it
		// Then it is rejected by the rule of the subclass
		assertRejectedAsNegative("secondAmount", new BigDecimal("-0.01"),
				() -> new SecondAmount(amount, MoneyMother.euro()));
	}

	@Test
	void acceptsAnotherAmountInTheSameCurrency() {
		// Given two amounts in euros
		FirstAmount first = new FirstAmount(MoneyMother.validAmount(), MoneyMother.euro());
		FirstAmount second = new FirstAmount(MoneyMother.zero(), MoneyMother.euro());

		// When the second one is required to be in the currency of the first one
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> first.requireSameCurrencyAs(second));
	}

	@Test
	void rejectsAnotherAmountInAnotherCurrency() {
		// Given an amount in euros and another in yen
		FirstAmount euros = new FirstAmount(MoneyMother.validAmount(), MoneyMother.euro());
		FirstAmount yen = new FirstAmount(new BigDecimal("100"), MoneyMother.yen());

		// When the amount in yen is required to be in euros
		// Then it is rejected, named after the amount in euros
		assertRejectedAsCurrencyMismatch("firstAmount", MoneyMother.euro(), MoneyMother.yen(),
				() -> euros.requireSameCurrencyAs(yen));
	}

	@ValueObjectName("firstAmount")
	private static final class FirstAmount extends Money {

		FirstAmount(BigDecimal amount, Currency currency) {
			super(amount, currency);
		}

	}

	@ValueObjectName("secondAmount")
	private static final class SecondAmount extends Money {

		SecondAmount(BigDecimal amount, Currency currency) {
			super(amount, currency);
		}

		@Override
		protected void validate() {
			Numbers.requireNotNegative(this);
		}

	}

}
