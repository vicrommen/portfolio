package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertCannotBeModified;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertContainsExactly;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertHasProducts;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertRejectedAsEmpty;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertRejectedAsNullLine;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertRejectedAsTooManyProducts;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.order_service.utils.mothers.order.RequestedLineMother;
import com.vromero.portfolio.order_service.utils.mothers.order.RequestedLinesMother;

class RequestedLinesTest {

	@Test
	void hasEachProductOnceInItsOrder() {
		// Given lines where the first product is repeated after another one
		RequestedLine first = RequestedLineMother.random();
		RequestedLine other = RequestedLineMother.random();
		RequestedLine repeated = RequestedLineMother.of(first.productId(), QuantityMother.of(2));

		// When the requested lines are created from them
		RequestedLines lines = RequestedLinesMother.of(first, other, repeated);

		// Then every line is kept, and each product is told once, where it first appears
		assertContainsExactly(List.of(first, other, repeated), lines);
		assertHasProducts(List.of(first.productId(), other.productId()), lines);
	}

	@Test
	void acceptsTheMaximumOfDifferentProducts() {
		// Given lines of 100 products, and one more that repeats the first
		List<RequestedLine> value = new ArrayList<>(RequestedLinesMother.valueOfProducts(100));
		value.add(value.getFirst());

		// When the requested lines are created from them
		RequestedLines lines = RequestedLines.of(value);

		// Then they are accepted: what is limited is the products, not the lines
		assertContainsExactly(value, lines);
	}

	@Test
	void rejectsMoreThanTheMaximumOfDifferentProducts() {
		// Given lines of 101 products
		List<RequestedLine> value = RequestedLinesMother.valueOfProducts(101);

		// When the requested lines are created from them
		// Then they are rejected, telling how to go on
		assertRejectedAsTooManyProducts(101, () -> RequestedLines.of(value));
	}

	@Test
	void isNotAffectedByChangesToTheOriginalList() {
		// Given a modifiable list
		List<RequestedLine> source = new ArrayList<>(RequestedLinesMother.valueOfProducts(1));

		// When the requested lines are created from it and the list is changed afterwards
		RequestedLines lines = RequestedLines.of(source);
		RequestedLines copy = RequestedLines.of(List.copyOf(source));
		source.add(RequestedLineMother.random());

		// Then they keep the original line, and cannot be modified either
		assertEquals(copy, lines);
		assertCannotBeModified(lines);
	}

	@Test
	void createsNothingFromNull() {
		// When they are created from null
		// Then there are none: their holder decides whether they are mandatory
		assertNothingCreatedFromNull(() -> RequestedLines.of(null));
	}

	@Test
	void rejectsAnEmptyList() {
		// When they are created from an empty list
		// Then they are rejected as empty
		assertRejectedAsEmpty(() -> RequestedLines.of(List.of()));
	}

	@Test
	void rejectsANullLineNamedAfterItsPosition() {
		// Given a list whose second line is null
		List<RequestedLine> value = Arrays.asList(RequestedLineMother.random(), null);

		// When they are created from it
		// Then they are rejected, naming the null line
		assertRejectedAsNullLine(1, () -> RequestedLines.of(value));
	}

}
