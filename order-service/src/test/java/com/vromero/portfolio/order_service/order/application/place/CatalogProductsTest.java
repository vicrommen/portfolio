package com.vromero.portfolio.order_service.order.application.place;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertRejectedAsNotAvailable;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLine;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLines;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLineMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.order_service.utils.mothers.order.RequestedLineMother;
import com.vromero.portfolio.order_service.utils.mothers.order.RequestedLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.place.CatalogProductsMother;

class CatalogProductsTest {

	@Test
	void completesTheRequestedLinesWithTheirNamesAndPrices() {
		// Given two products with different prices, answered by the catalog in another order
		OrderLine first = OrderLineMother.withUnitPrice(OrderLineMother.random(), PriceMother.inEuros("10.00"));
		OrderLine second = OrderLineMother.withQuantity(OrderLineMother.random(), QuantityMother.of(7));
		CatalogProducts products = CatalogProductsMother.from(second, first);

		// When the lines that ask for them are completed
		OrderLines lines = products.toOrderLines(
				RequestedLinesMother.of(RequestedLineMother.from(first), RequestedLineMother.from(second)));

		// Then each one has the name and price of its product, its own quantity and its position
		assertEquals(OrderLinesMother.of(first, second), lines);
	}

	@Test
	void mergesTheLinesThatRepeatAProduct() {
		// Given a product, and two lines that ask for 3 and 2 units of it
		OrderLine line = OrderLineMother.withQuantity(OrderLineMother.random(), QuantityMother.of(3));
		RequestedLine repeated = RequestedLineMother.of(line.productId(), QuantityMother.of(2));

		// When they are completed
		OrderLines lines = CatalogProductsMother.from(line)
				.toOrderLines(RequestedLinesMother.of(RequestedLineMother.from(line), repeated));

		// Then there is a single line, with the 5 units
		assertEquals(OrderLinesMother.of(OrderLineMother.withQuantity(line, QuantityMother.of(5))), lines);
	}

	@Test
	void rejectsTheProductsThatAreMissingNamingAllOfThem() {
		// Given three requested products, of which only the second one is available
		OrderLine available = OrderLineMother.random();
		RequestedLine first = RequestedLineMother.random();
		RequestedLine third = RequestedLineMother.random();
		RequestedLines requested = RequestedLinesMother.of(first, RequestedLineMother.from(available), third);

		// When the lines are completed
		// Then they are rejected, naming the other two
		assertRejectedAsNotAvailable(List.of(first.productId(), third.productId()),
				() -> CatalogProductsMother.from(available).toOrderLines(requested));
	}

	@Test
	void rejectsEveryProductWhenNoneIsAvailable() {
		// Given a requested product, and none available
		RequestedLine line = RequestedLineMother.random();

		// When the lines are completed
		// Then they are rejected, naming it
		assertRejectedAsNotAvailable(List.of(line.productId()),
				() -> CatalogProductsMother.of().toOrderLines(RequestedLinesMother.of(line)));
	}

}
