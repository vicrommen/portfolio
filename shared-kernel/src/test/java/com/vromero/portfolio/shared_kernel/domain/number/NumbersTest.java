package com.vromero.portfolio.shared_kernel.domain.number;

import static com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions.assertRejectedAsTooSmall;
import static com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions.assertRejectedAsZero;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.math.BigDecimal;
import java.util.Currency;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

class NumbersTest {

	@Test
	void acceptsZeroAsNotNegative() {
		// Given an amount of zero
		SampleAmount money = new SampleAmount(MoneyMother.zero(), MoneyMother.euro());

		// When it is required not to be negative
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> Numbers.requireNotNegative(money));
	}

	@Test
	void rejectsANegativeAmount() {
		// Given an amount below zero
		SampleAmount money = new SampleAmount(MoneyMother.negativeAmount(), MoneyMother.euro());

		// When it is required not to be negative
		// Then it is rejected, named after the amount
		assertRejectedAsNegative("sampleAmount", money.amount(), () -> Numbers.requireNotNegative(money));
	}

	@Test
	void acceptsZeroAsANotNegativeNumber() {
		// When zero is required not to be negative
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> Numbers.requireNotNegative(ValueUtils.of("sample", 0L)));
	}

	@Test
	void rejectsANegativeNumber() {
		// When a number below zero is required not to be negative
		// Then it is rejected, named after the value
		assertRejectedAsNegative("sample", -1L, () -> Numbers.requireNotNegative(ValueUtils.of("sample", -1L)));
	}

	@Test
	void acceptsTheMinimum() {
		// When the minimum is required to be at least the minimum
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> Numbers.requireAtLeast(ValueUtils.of("sample", 1), 1));
	}

	@Test
	void rejectsANumberBelowTheMinimum() {
		// When a number below the minimum is required to be at least the minimum
		// Then it is rejected, named after the value
		assertRejectedAsTooSmall("sample", 1, 0, () -> Numbers.requireAtLeast(ValueUtils.of("sample", 0), 1));
	}

	@ParameterizedTest
	@ValueSource(ints = { 1, -1 })
	void acceptsANumberOtherThanZero(int number) {
		// When a number other than zero is required not to be zero
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> Numbers.requireNotZero(ValueUtils.of("sample", number)));
	}

	@Test
	void rejectsZero() {
		// When zero is required not to be zero
		// Then it is rejected, named after the value
		assertRejectedAsZero("sample", () -> Numbers.requireNotZero(ValueUtils.of("sample", 0)));
	}

	@Test
	void acceptsAnAmountOtherThanZero() {
		// Given an amount other than zero
		SampleAmount money = new SampleAmount(MoneyMother.negativeAmount(), MoneyMother.euro());

		// When it is required not to be zero
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> Numbers.requireNotZero(money));
	}

	@Test
	void rejectsAnAmountOfZero() {
		// Given an amount of zero
		SampleAmount money = new SampleAmount(MoneyMother.zero(), MoneyMother.euro());

		// When it is required not to be zero
		// Then it is rejected, named after the amount
		assertRejectedAsZero("sampleAmount", () -> Numbers.requireNotZero(money));
	}

	@ValueObjectName("sampleAmount")
	private static final class SampleAmount extends Money {

		SampleAmount(BigDecimal amount, Currency currency) {
			super(amount, currency);
		}

	}

}
