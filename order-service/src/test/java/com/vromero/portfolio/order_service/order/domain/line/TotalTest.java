package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertRejectedAsNullTotal;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertRejectedAsCurrencyMismatch;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertHasAmount;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertNotEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertRejectedAsNullQuantity;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertRejectedAsNullUnitPrice;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

class TotalTest {

	@Test
	void isTheUnitPriceMultipliedByTheQuantity() {
		// Given a unit price of 12.50 EUR and a quantity of 3
		Price unitPrice = PriceMother.inEuros("12.50");
		Quantity quantity = QuantityMother.of(3);

		// When the Total is calculated
		Total total = Total.of(unitPrice, quantity);

		// Then it is 37.50 EUR
		assertHasAmount("37.50", MoneyMother.euro(), total);
	}

	@Test
	void isZeroWhenTheUnitPriceIsFree() {
		// Given a free unit price
		Price unitPrice = PriceMother.free();

		// When the Total is calculated for any quantity
		Total total = Total.of(unitPrice, QuantityMother.random());

		// Then it is zero
		assertHasAmount("0.00", MoneyMother.euro(), total);
	}

	@Test
	void rebuildsFromAnAmount() {
		// Given an amount of 37.50 EUR
		BigDecimal amount = new BigDecimal("37.50");

		// When the Total is rebuilt from it
		Total total = Total.of(amount, MoneyMother.euro());

		// Then it holds that amount
		assertHasAmount("37.50", MoneyMother.euro(), total);
	}

	@Test
	void rejectsRebuildingFromANegativeAmount() {
		// Given a negative amount
		BigDecimal amount = MoneyMother.negativeAmount();

		// When the Total is rebuilt from it
		// Then it is rejected as negative
		assertRejectedAsNegative(amount, () -> Total.of(amount, MoneyMother.euro()));
	}

	@Test
	void isNotEqualToAPriceWithTheSameAmount() {
		// Given a unit price and a quantity of one
		Price unitPrice = PriceMother.random();

		// When the Total is calculated
		Total total = Total.of(unitPrice, QuantityMother.of(1));

		// Then it is not equal to the price, although the amount is the same
		assertNotEquals(unitPrice, total);
	}

	@Test
	void rejectsNullUnitPrice() {
		// When the Total is calculated without a unit price
		// Then it is rejected as null
		assertRejectedAsNullUnitPrice(() -> Total.of(null, QuantityMother.random()));
	}

	@Test
	void rejectsNullQuantity() {
		// When the Total is calculated without a quantity
		// Then it is rejected as null
		assertRejectedAsNullQuantity(() -> Total.of(PriceMother.random(), null));
	}

	@Test
	void addsAnotherTotal() {
		// Given a total of 37.50 EUR and another of 2.00 EUR
		Total first = Total.of(PriceMother.inEuros("12.50"), QuantityMother.of(3));
		Total second = Total.of(PriceMother.inEuros("1.00"), QuantityMother.of(2));

		// When they are added
		Total sum = first.add(second);

		// Then the result is 39.50 EUR
		assertHasAmount("39.50", MoneyMother.euro(), sum);
	}

	@Test
	void rejectsAddingATotalInAnotherCurrency() {
		// Given a total in euros and another in yen
		Total euros = Total.of(PriceMother.inEuros("12.50"), QuantityMother.of(1));
		Total yen = Total.of(PriceMother.inYen("100"), QuantityMother.of(1));

		// When they are added
		// Then it is rejected, since amounts in different currencies are never mixed
		assertRejectedAsCurrencyMismatch(MoneyMother.euro(), MoneyMother.yen(), () -> euros.add(yen));
	}

	@Test
	void rejectsAddingANullTotal() {
		// Given a total
		Total total = Total.of(PriceMother.random(), QuantityMother.random());

		// When null is added to it
		// Then it is rejected as null
		assertRejectedAsNullTotal(() -> total.add(null));
	}

}
