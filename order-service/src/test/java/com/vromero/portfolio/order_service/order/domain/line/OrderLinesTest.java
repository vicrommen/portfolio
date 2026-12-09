package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertCannotBeModified;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertContainsExactly;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertHasTotal;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertRejectedAsConflicting;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertRejectedAsEmpty;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertRejectedAsMixedCurrencies;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertRejectedAsNullLine;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.OrderLineMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.order_service.utils.mothers.order.ProductIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

class OrderLinesTest {

	@Test
	void keepsTheLinesInTheirOrder() {
		// Given two lines of different products
		OrderLine first = OrderLineMother.random();
		OrderLine second = OrderLineMother.random();

		// When the order lines are created from them
		OrderLines lines = OrderLinesMother.of(first, second);

		// Then they contain both, in the same order
		assertContainsExactly(List.of(first, second), lines);
	}

	@Test
	void mergesLinesOfTheSameProductAtTheFirstPosition() {
		// Given a line of a product, a line of another product and a second line of the first product
		ProductId productId = ProductIdMother.random();
		OrderLine first = OrderLineMother.forProduct(productId, PriceMother.random(), QuantityMother.of(3));
		OrderLine other = OrderLineMother.random();
		OrderLine repeated = OrderLineMother.forProduct(productId, PriceMother.random(), QuantityMother.of(2));

		// When the order lines are created from them
		OrderLines lines = OrderLinesMother.of(first, other, repeated);

		// Then the repeated product is a single line with the sum of the quantities, where it first appeared
		assertContainsExactly(
				List.of(OrderLineMother.forProduct(productId, PriceMother.random(), QuantityMother.of(5)), other),
				lines);
	}

	@Test
	void rejectsLinesOfTheSameProductThatCannotBeMerged() {
		// Given two lines of the same product with different unit prices
		OrderLine line = OrderLineMother.random();
		OrderLine otherPrice = OrderLineMother.withUnitPrice(line, PriceMother.inEuros("99.99"));

		// When the order lines are created from them
		// Then they are rejected as conflicting
		assertRejectedAsConflicting(line, otherPrice, () -> OrderLinesMother.of(line, otherPrice));
	}

	@Test
	void calculatesTheTotalOfEveryLine() {
		// Given a line of 37.50 EUR and another of 2.00 EUR
		OrderLine first = OrderLineMother.forProduct(ProductIdMother.random(), PriceMother.inEuros("12.50"),
				QuantityMother.of(3));
		OrderLine second = OrderLineMother.forProduct(ProductIdMother.random(), PriceMother.inEuros("1.00"),
				QuantityMother.of(2));

		// When the order lines are created from them
		OrderLines lines = OrderLinesMother.of(first, second);

		// Then their total is 39.50 EUR
		assertHasTotal("39.50", MoneyMother.euro(), lines);
	}

	@Test
	void isNotAffectedByChangesToTheOriginalList() {
		// Given a modifiable list with one line
		List<OrderLine> source = new ArrayList<>(List.of(OrderLineMother.random()));

		// When the order lines are created from it and the list is changed afterwards
		OrderLines lines = OrderLines.of(source);
		OrderLines copy = OrderLines.of(List.copyOf(source));
		source.add(OrderLineMother.random());

		// Then the order lines keep the original line
		assertEquals(copy, lines);
	}

	@Test
	void cannotBeModified() {
		// When order lines are created
		OrderLines lines = OrderLinesMother.random();

		// Then their list cannot be modified
		assertCannotBeModified(lines);
	}

	@Test
	void isEqualWhenLinesAreEqual() {
		// Given order lines
		OrderLines lines = OrderLinesMother.random();

		// When others are created with the same lines
		OrderLines sameLines = OrderLines.of(lines.value());

		// Then both are equal
		assertEquals(lines, sameLines);
	}

	@Test
	void rejectsLinesInDifferentCurrencies() {
		// Given a line in euros and another in yen
		OrderLine euros = OrderLineMother.forProduct(ProductIdMother.random(), PriceMother.inEuros("12.50"),
				QuantityMother.random());
		OrderLine yen = OrderLineMother.forProduct(ProductIdMother.random(), PriceMother.inYen("100"),
				QuantityMother.random());

		// When the order lines are created from them
		// Then they are rejected, since amounts in different currencies are never mixed
		assertRejectedAsMixedCurrencies(MoneyMother.euro(), MoneyMother.yen(), () -> OrderLinesMother.of(euros, yen));
	}

	@Test
	void createsNothingFromNull() {
		// When a OrderLines is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> OrderLines.of(null));
	}

	@Test
	void rejectsEmptyList() {
		// When the order lines are created from an empty list
		// Then they are rejected as empty
		assertRejectedAsEmpty(() -> OrderLines.of(List.of()));
	}

	@Test
	void rejectsNullLineNamedAfterItsPosition() {
		// Given a list whose second line is null
		List<OrderLine> value = Arrays.asList(OrderLineMother.random(), null);

		// When the order lines are created from it
		// Then they are rejected, naming the null line
		assertRejectedAsNullLine(1, () -> OrderLines.of(value));
	}

}
