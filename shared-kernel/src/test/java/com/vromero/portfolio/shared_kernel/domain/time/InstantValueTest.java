package com.vromero.portfolio.shared_kernel.domain.time;

import static com.vromero.portfolio.shared_kernel.utils.assertions.InstantValueAssertions.assertCreatedFromTruncated;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions.assertRejectedAsNull;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertEquals;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Tests the behaviour every moment value object inherits from {@link InstantValue}, through a minimal
 * subclass.
 */
class InstantValueTest {

	@Test
	void truncatesTheMomentToMicroseconds() {
		// Given a moment with nanoseconds
		Instant moment = InstantMother.withNanoseconds();

		// When a value is created from it
		SampleAt value = new SampleAt(moment);

		// Then it holds the moment truncated to microseconds
		assertCreatedFromTruncated(moment, value);
	}

	@Test
	void isEqualToTheValueOfTheTruncatedMoment() {
		// Given a moment with nanoseconds and the same moment truncated to microseconds
		Instant moment = InstantMother.withNanoseconds();
		Instant truncated = Instant.parse("2026-01-14T10:00:00.123456Z");

		// When a value is created from each of them
		SampleAt precise = new SampleAt(moment);
		SampleAt stored = new SampleAt(truncated);

		// Then both are equal, as a value read back from persistence is equal to the one stored
		assertEquals(stored, precise);
	}

	@Test
	void rejectsNull() {
		// When a value is created from a null moment
		// Then it is rejected as null
		assertRejectedAsNull("sampleAt", () -> new SampleAt(null));
	}

	@ValueObjectName("sampleAt")
	private static final class SampleAt extends InstantValue {

		SampleAt(Instant value) {
			super(value);
		}

	}

}
