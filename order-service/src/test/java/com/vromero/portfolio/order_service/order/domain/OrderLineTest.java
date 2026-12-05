package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLineAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLineAssertions.assertHasTotal;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLineAssertions.assertNotEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLineAssertions.assertRejectedAsMissing;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.OrderLineMother;
import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.order_service.utils.mothers.order.ProductIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.ProductNameMother;
import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

class OrderLineTest {

	@Test
	void calculatesTheTotalFromUnitPriceAndQuantity() {
		// Given a unit price of 12.50 EUR and a quantity of 3
		Price unitPrice = PriceMother.inEuros("12.50");
		Quantity quantity = QuantityMother.of(3);

		// When an order line is created with them
		OrderLine line = OrderLineMother.of(ProductIdMother.random(), ProductNameMother.random(), unitPrice,
				quantity);

		// Then its total is 37.50 EUR
		assertHasTotal("37.50", MoneyMother.euro(), line);
	}

	@Test
	void isEqualWhenAllPartsAreEqual() {
		// Given an order line
		OrderLine line = OrderLineMother.random();

		// When another one is created with the same parts
		OrderLine sameParts = OrderLineMother.copyOf(line);

		// Then both are equal
		assertEquals(line, sameParts);
	}

	@Test
	void isNotEqualWhenAnyPartDiffers() {
		// Given an order line
		OrderLine line = OrderLineMother.random();

		// When another one only differs in its quantity
		OrderLine otherQuantity = OrderLineMother.withQuantity(line, QuantityMother.of(1));

		// Then they are not equal
		assertNotEquals(line, otherQuantity);
	}

	@Test
	void rejectsMissingProductId() {
		// When an order line is created without product id
		// Then it is rejected
		assertRejectedAsMissing("productId", () -> OrderLineMother.of(null, ProductNameMother.random(),
				PriceMother.random(), QuantityMother.random()));
	}

	@Test
	void rejectsMissingProductName() {
		// When an order line is created without product name
		// Then it is rejected
		assertRejectedAsMissing("productName", () -> OrderLineMother.of(ProductIdMother.random(), null,
				PriceMother.random(), QuantityMother.random()));
	}

	@Test
	void rejectsMissingUnitPrice() {
		// When an order line is created without unit price
		// Then it is rejected
		assertRejectedAsMissing("unitPrice", () -> OrderLineMother.of(ProductIdMother.random(),
				ProductNameMother.random(), null, QuantityMother.random()));
	}

	@Test
	void rejectsMissingQuantity() {
		// When an order line is created without quantity
		// Then it is rejected
		assertRejectedAsMissing("quantity", () -> OrderLineMother.of(ProductIdMother.random(),
				ProductNameMother.random(), PriceMother.random(), null));
	}

}
