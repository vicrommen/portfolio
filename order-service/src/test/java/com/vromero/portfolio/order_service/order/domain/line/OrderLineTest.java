package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLineAssertions.assertRejectedAsOtherProduct;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLineAssertions.assertRejectedAsConflicting;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLineAssertions.assertHasQuantity;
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

	@Test
	void mergesALineOfTheSameProductAddingTheQuantities() {
		// Given a line with a quantity of 3 and another of the same product with a quantity of 2
		OrderLine line = OrderLineMother.withQuantity(OrderLineMother.random(), QuantityMother.of(3));
		OrderLine sameProduct = OrderLineMother.withQuantity(line, QuantityMother.of(2));

		// When they are merged
		OrderLine merged = line.mergeWith(sameProduct);

		// Then the result has a quantity of 5
		assertHasQuantity(5, merged);
	}

	@Test
	void rejectsMergingALineWithAnotherUnitPrice() {
		// Given two lines of the same product with different unit prices
		OrderLine line = OrderLineMother.random();
		OrderLine otherPrice = OrderLineMother.withUnitPrice(line, PriceMother.inEuros("99.99"));

		// When they are merged
		// Then it is rejected, since adding the quantities would hide the difference
		assertRejectedAsConflicting(line, otherPrice, () -> line.mergeWith(otherPrice));
	}

	@Test
	void rejectsMergingALineWithAnotherProductName() {
		// Given two lines of the same product with different names
		OrderLine line = OrderLineMother.random();
		OrderLine otherName = OrderLineMother.withProductName(line, ProductName.of("Other name"));

		// When they are merged
		// Then it is rejected, since adding the quantities would hide the difference
		assertRejectedAsConflicting(line, otherName, () -> line.mergeWith(otherName));
	}

	@Test
	void rejectsMergingALineOfAnotherProduct() {
		// Given two lines of different products
		OrderLine line = OrderLineMother.random();
		OrderLine otherProduct = OrderLineMother.random();

		// When they are merged
		// Then it is rejected as a programming error
		assertRejectedAsOtherProduct(() -> line.mergeWith(otherProduct));
	}

}
