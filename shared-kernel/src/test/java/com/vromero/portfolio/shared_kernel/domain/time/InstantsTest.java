package com.vromero.portfolio.shared_kernel.domain.time;

import static com.vromero.portfolio.shared_kernel.utils.assertions.InstantsAssertions.assertRejectedAsFuture;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class InstantsTest {

	private final Clock clock = InstantMother.fixedClock();

	@Test
	void acceptsAPastMoment() {
		// Given a moment before now
		Instant value = InstantMother.past();

		// When it is required not to be in the future
		// Then it is accepted
		assertThatNoException()
				.isThrownBy(() -> Instants.requireNotInFuture(ValueUtils.of("sampleAt", value), clock));
	}

	@Test
	void acceptsTheCurrentMoment() {
		// Given the current moment
		Instant value = InstantMother.now();

		// When it is required not to be in the future
		// Then it is accepted
		assertThatNoException()
				.isThrownBy(() -> Instants.requireNotInFuture(ValueUtils.of("sampleAt", value), clock));
	}

	@Test
	void rejectsAFutureMoment() {
		// Given a moment after now
		Instant value = InstantMother.future();

		// When it is required not to be in the future
		// Then it is rejected, named after the value
		assertRejectedAsFuture("sampleAt", value,
				() -> Instants.requireNotInFuture(ValueUtils.of("sampleAt", value), clock));
	}

}
