package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertHasAmount;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertNotEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertRejectedAsNullQuantity;
import static com.vromero.portfolio.order_service.utils.assertions.order.TotalAssertions.assertRejectedAsNullUnitPrice;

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

}
