package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertNotEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertRejectedAsMissing;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.ProductIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.order_service.utils.mothers.order.RequestedLineMother;

class RequestedLineTest {

	@Test
	void isEqualWhenItsPartsAreEqual() {
		// Given a requested line
		RequestedLine line = RequestedLineMother.random();

		// When another is created with the same parts
		RequestedLine same = RequestedLineMother.of(line.productId(), line.quantity());

		// Then both are equal
		assertEquals(line, same);
	}

	@Test
	void isNotEqualWhenAnyPartDiffers() {
		// Given a requested line
		RequestedLine line = RequestedLineMother.random();

		// When others are created with another product or another quantity
		// Then they are not equal to it
		assertNotEquals(line, RequestedLineMother.of(ProductIdMother.random(), line.quantity()));
		assertNotEquals(line, RequestedLineMother.of(line.productId(), QuantityMother.of(99)));
	}

	@Test
	void rejectsAMissingProduct() {
		// When a requested line is created without product
		// Then it is rejected, naming it
		assertRejectedAsMissing("productId", () -> RequestedLineMother.of(null, QuantityMother.random()));
	}

	@Test
	void rejectsAMissingQuantity() {
		// When a requested line is created without quantity
		// Then it is rejected, naming it
		assertRejectedAsMissing("quantity", () -> RequestedLineMother.of(ProductIdMother.random(), null));
	}

}
