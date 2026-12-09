package com.vromero.portfolio.order_service.order.domain.status;

import static com.vromero.portfolio.order_service.utils.assertions.order.RejectionReasonAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.RejectionReasonAssertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.RejectionReasonAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.order_service.utils.assertions.order.RejectionReasonAssertions.assertRejectedAsTooLong;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.RejectionReasonMother;

class RejectionReasonTest {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = RejectionReasonMother.validValueWithSurroundingSpaces();

		// When a RejectionReason is created from it
		RejectionReason created = RejectionReason.of(value);

		// Then it holds the value without them
		assertHasValue(RejectionReasonMother.validValue(), created);
	}

	@Test
	void acceptsValueOfMaximumLength() {
		// Given a value with the maximum length
		String value = RejectionReasonMother.valueOfMaximumLength();

		// When a RejectionReason is created from it
		RejectionReason created = RejectionReason.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given a RejectionReason
		RejectionReason existing = RejectionReasonMother.random();

		// When another one is created with the same value
		RejectionReason sameValue = RejectionReason.of(existing.value());

		// Then both are equal
		assertEquals(existing, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a RejectionReason is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> RejectionReason.of(null));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = RejectionReasonMother.blankValue();

		// When a RejectionReason is created from it
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> RejectionReason.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a value longer than the maximum
		String value = RejectionReasonMother.tooLongValue();

		// When a RejectionReason is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong(value.length(), () -> RejectionReason.of(value));
	}

	@Test
	void acceptsLineBreaks() {
		// Given a value with a line break
		String value = RejectionReasonMother.multiLineValue();

		// When a RejectionReason is created from it
		RejectionReason created = RejectionReason.of(value);

		// Then it holds that value
		assertHasValue(value, created);
	}

}
