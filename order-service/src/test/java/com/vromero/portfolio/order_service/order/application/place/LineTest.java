package com.vromero.portfolio.order_service.order.application.place;

import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.RequestedLinesAssertions.assertRejectedAsNullLine;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.line.RequestedLines;
import com.vromero.portfolio.order_service.utils.mothers.order.RequestedLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.place.LineMother;

class LineTest {

	@Test
	void convertsEveryLineIntoTheSameRequestedLine() {
		// Given requested lines, sent as scalars
		RequestedLines expected = RequestedLinesMother.random();
		List<Line> lines = expected.value().stream().map(LineMother::from).toList();

		// When they are converted into value objects
		RequestedLines converted = Line.toRequestedLines(lines);

		// Then every part of every line is kept
		assertEquals(expected, converted);
	}

	@Test
	void createsNothingFromMissingLines() {
		// When missing lines are converted
		// Then there are none, for the order to reject as mandatory
		assertNothingCreatedFromNull(() -> Line.toRequestedLines(null));
	}

	@Test
	void keepsAMissingLineForTheDomainToReject() {
		// Given lines where the second one is missing
		List<Line> lines = Arrays.asList(LineMother.random(), null);

		// When they are converted
		// Then the requested lines reject the missing one, at its position
		assertRejectedAsNullLine(1, () -> Line.toRequestedLines(lines));
	}

	@Test
	void keepsAMissingQuantityForTheDomainToRejectAtItsLine() {
		// Given lines where the second one has no quantity
		List<Line> lines = List.of(LineMother.random(), LineMother.withoutQuantity());

		// When they are converted
		// Then the requested line rejects the missing quantity, named after the position of the line
		assertRejectedAsMissing("lines[1].quantity", () -> Line.toRequestedLines(lines));
	}

}
