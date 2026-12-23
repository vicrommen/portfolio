package com.vromero.portfolio.inventory_service.stock.domain.timestamp;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.UpdatedAtAssertions.assertCreatedFrom;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.UpdatedAtAssertions.assertEquals;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.UpdatedAtAssertions.assertRejectedAsBeforeCreation;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.UpdatedAtAssertions.assertRejectedAsFuture;
import static org.assertj.core.api.Assertions.assertThatNoException;

import static com.vromero.portfolio.shared_kernel.utils.assertions.InstantValueAssertions.assertCreatedFromTruncated;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.stock.CreatedAtMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class UpdatedAtTest {

	private final Clock clock = InstantMother.fixedClock();

	@Test
	void isTheCurrentMomentOfTheClock() {
		// When a UpdatedAt is taken now
		UpdatedAt updatedAt = UpdatedAt.now(clock);

		// Then it holds the current moment of the clock
		assertCreatedFrom(InstantMother.now(), updatedAt);
	}

	@Test
	void createsFromPastMoment() {
		// Given a moment before now
		Instant value = InstantMother.past();

		// When a UpdatedAt is created from it
		UpdatedAt updatedAt = UpdatedAt.of(value, clock);

		// Then it holds that moment
		assertCreatedFrom(value, updatedAt);
	}

	@Test
	void createsFromTheCreationOfWhatCausedTheUpdate() {
		// Given the creation moment of what caused the update
		CreatedAt createdAt = CreatedAtMother.random();

		// When a UpdatedAt is created from it
		UpdatedAt updatedAt = UpdatedAt.of(createdAt);

		// Then it holds the same moment
		assertCreatedFrom(createdAt.value(), updatedAt);
	}

	@Test
	void truncatesTheMomentToMicroseconds() {
		// Given a past moment with nanoseconds
		Instant value = InstantMother.withNanoseconds();

		// When a UpdatedAt is created from it
		UpdatedAt updatedAt = UpdatedAt.of(value, clock);

		// Then it holds the moment truncated to microseconds
		assertCreatedFromTruncated(value, updatedAt);
	}

	@Test
	void isEqualWhenValuesAreEqual() {
		// Given an existing UpdatedAt
		UpdatedAt updatedAt = UpdatedAtMother.random();

		// When another UpdatedAt is created with the same moment
		UpdatedAt sameValue = UpdatedAtMother.at(updatedAt.value());

		// Then both are equal
		assertEquals(updatedAt, sameValue);
	}

	@Test
	void createsNothingFromNull() {
		// When a UpdatedAt is created from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> UpdatedAt.of(null, clock));
	}

	@Test
	void rejectsFutureMoment() {
		// Given a moment after now
		Instant value = InstantMother.future();

		// When a UpdatedAt is created from it
		// Then it is rejected as in the future
		assertRejectedAsFuture(value, () -> UpdatedAt.of(value, clock));
	}

	@Test
	void restoresAMomentEvenIfItIsInTheFuture() {
		// Given a stored moment that is after now
		Instant value = InstantMother.future();

		// When a UpdatedAt is restored from it
		UpdatedAt restored = UpdatedAt.restore(value);

		// Then it holds that moment, because it was valid when it was stored
		assertCreatedFrom(value, restored);
	}

	@Test
	void createsNothingWhenRestoringFromNull() {
		// Given no stored moment
		// When a UpdatedAt is restored from null
		// Then there is none: its holder decides whether it is mandatory
		assertNothingCreatedFromNull(() -> UpdatedAt.restore(null));
	}

	@Test
	void acceptsUpdateAtTheMomentOfCreation() {
		// Given a stock created and updated at the same moment
		CreatedAt createdAt = CreatedAtMother.at(InstantMother.past());
		UpdatedAt updatedAt = UpdatedAtMother.at(InstantMother.past());

		// When the update is validated against the creation
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> updatedAt.validateNotBefore(createdAt));
	}

	@Test
	void rejectsUpdateBeforeCreation() {
		// Given a stock updated before it was created
		CreatedAt createdAt = CreatedAtMother.at(InstantMother.now());
		UpdatedAt updatedAt = UpdatedAtMother.at(InstantMother.past());

		// When the update is validated against the creation
		// Then it is rejected as before the creation
		assertRejectedAsBeforeCreation(updatedAt, createdAt, () -> updatedAt.validateNotBefore(createdAt));
	}

}
