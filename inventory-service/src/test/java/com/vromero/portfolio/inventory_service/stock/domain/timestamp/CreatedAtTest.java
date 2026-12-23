package com.vromero.portfolio.inventory_service.stock.domain.timestamp;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.CreatedAtAssertions.assertCreatedFrom;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.CreatedAtAssertions.assertEquals;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.CreatedAtAssertions.assertRejectedAsFuture;

import static com.vromero.portfolio.shared_kernel.utils.assertions.InstantValueAssertions.assertCreatedFromTruncated;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.stock.CreatedAtMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class CreatedAtTest {

	private final Clock clock = InstantMother.fixedClock();

	@Test
	void isTheCurrentMomentOfTheClock() {
		// When a CreatedAt is taken now
		CreatedAt createdAt = CreatedAt.now(clock);

		// Then it holds the current moment of the clock
		assertCreatedFrom(InstantMother.now(), createdAt);
	}

	@Test
	void createsFromPastMoment() {
		// Given a moment before now
		Instant value = InstantMother.past();

		// When a CreatedAt is created from it
		CreatedAt createdAt = CreatedAt.of(value, clock);

		// Then it holds that moment
		assertCreatedFrom(value, createdAt);
	}

	@Test
	void truncatesTheMomentToMicroseconds() {
		// Given a past moment with nanoseconds
		Instant value = InstantMother.withNanoseconds();

		// When a CreatedAt is created from it
		CreatedAt createdAt = CreatedAt.of(value, clock);

		// Then it holds the moment truncated to microseconds
		assertCreatedFromTruncated(value, createdAt);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing CreatedAt
		CreatedAt createdAt = CreatedAtMother.random();

		// When another CreatedAt is created with the same moment
		CreatedAt sameValue = CreatedAtMother.at(createdAt.value());

		// Then both are equal
		assertEquals(createdAt, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a CreatedAt is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> CreatedAt.of(null, clock));
	}

	@Test
	void rejectsFutureMoment() {
		// Given a moment after now
		Instant value = InstantMother.future();

		// When a CreatedAt is created from it
		// Then it is rejected as in the future
		assertRejectedAsFuture(value, () -> CreatedAt.of(value, clock));
	}

	@Test
	void restoresAMomentEvenIfItIsInTheFuture() {
		// Given a stored moment that is after now
		Instant value = InstantMother.future();

		// When a CreatedAt is restored from it
		CreatedAt restored = CreatedAt.restore(value);

		// Then it holds that moment, because it was valid when it was stored
		assertCreatedFrom(value, restored);
	}

	@Test
	void createsNothingWhenRestoringFromNull() {
		// Given no stored moment
		// When a CreatedAt is restored from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> CreatedAt.restore(null));
	}

}
