package com.vromero.portfolio.order_service.order.infrastructure.api.rest.place;

import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother;
import com.vromero.portfolio.order_service.utils.mothers.order.place.LineMother;

class PlaceOrderLineRequestTest {

	@Test
	void convertsEveryLineIntoTheSameLine() {
		// Given lines, as a client sends them
		List<Line> expected = List.of(LineMother.random(), LineMother.random());
		List<PlaceOrderLineRequest> lines = expected.stream().map(PlaceOrderLineRequestMother::from).toList();

		// When they are converted into the lines of the use case
		List<Line> converted = PlaceOrderLineRequest.toLines(lines);

		// Then every part of every line is kept
		assertThat(converted).isEqualTo(expected);
	}

	@Test
	void createsNothingFromMissingLines() {
		// When missing lines are converted
		// Then there are none, for the domain to reject as mandatory
		assertNothingCreatedFromNull(() -> PlaceOrderLineRequest.toLines(null));
	}

	@Test
	void keepsAMissingLineForTheDomainToReject() {
		// Given lines where the second one is missing
		List<PlaceOrderLineRequest> lines = Arrays.asList(PlaceOrderLineRequestMother.random(), null);

		// When they are converted
		// Then the missing one is kept, at its position
		assertThat(PlaceOrderLineRequest.toLines(lines)).hasSize(2).last().isNull();
	}

	@Test
	void keepsAMissingUnitPriceForTheDomainToReject() {
		// Given a line without unit price
		PlaceOrderLineRequest line = PlaceOrderLineRequestMother.withoutUnitPrice();

		// When it is converted
		Line converted = line.toLine();

		// Then it has neither amount nor currency
		assertThat(converted.unitPrice()).isNull();
		assertThat(converted.currency()).isNull();
	}

}
