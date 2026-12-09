package com.vromero.portfolio.order_service.order.domain.status;

import static com.vromero.portfolio.order_service.utils.assertions.order.CancellationReasonAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.CancellationReasonAssertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.CancellationReasonAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.order_service.utils.assertions.order.CancellationReasonAssertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.CancellationReasonMother;

class CancellationReasonTest {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = CancellationReasonMother.validValueWithSurroundingSpaces();

		// When a CancellationReason is created from it
		CancellationReason created = CancellationReason.of(value);

		// Then it holds the value without them
		assertHasValue(CancellationReasonMother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = CancellationReasonMother.valueOfMaximumLength();

		// When a CancellationReason is created from it
		CancellationReason created = CancellationReason.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given a CancellationReason
		CancellationReason existing = CancellationReasonMother.random();

		// When another one is created with the same value
		CancellationReason sameValue = CancellationReason.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a CancellationReason is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> CancellationReason.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = CancellationReasonMother.blankValue();

		// When a CancellationReason is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> CancellationReason.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = CancellationReasonMother.tooLongValue();

		// When a CancellationReason is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> CancellationReason.of(value));
	}

	@Test
	void acceptsLineBreaks() {
		// Given a value with a line break
		String value = CancellationReasonMother.multiLineValue();

		// When a CancellationReason is created from it
		CancellationReason created = CancellationReason.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

}
