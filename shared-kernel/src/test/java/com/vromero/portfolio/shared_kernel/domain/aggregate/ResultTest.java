package com.vromero.portfolio.shared_kernel.domain.aggregate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.id.Id;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Tests {@link Result} through a minimal aggregate and event.
 */
class ResultTest {

	@Test
	void changedHoldsTheNewAggregateAndItsEvent() {
		// Given an aggregate and the event of its change
		SampleAggregate aggregate = new SampleAggregate(new SampleId(IdMother.validValue()), null);
		SampleEvent event = new SampleEvent(InstantMother.now());

		// When the result of a change is created
		Result<SampleAggregate, SampleEvent> result = Result.changed(aggregate, event);

		// Then it holds both and reports a change
		assertThat(result.value()).isSameAs(aggregate);
		assertThat(result.event()).containsSame(event);
		assertThat(result.changed()).isTrue();
	}

	@Test
	void unchangedHoldsTheSameAggregateWithoutEvent() {
		// Given an aggregate already in the requested state
		SampleAggregate aggregate = new SampleAggregate(new SampleId(IdMother.validValue()), null);

		// When the result of an operation that changed nothing is created
		Result<SampleAggregate, SampleEvent> result = Result.unchanged(aggregate);

		// Then it holds the same aggregate, no event, and reports no change
		assertThat(result.value()).isSameAs(aggregate);
		assertThat(result.event()).isEmpty();
		assertThat(result.changed()).isFalse();
	}

	@Test
	void rejectsAChangeWithoutEvent() {
		// Given an aggregate
		SampleAggregate aggregate = new SampleAggregate(new SampleId(IdMother.validValue()), null);

		// When the result of a change is created without its event
		// Then it is rejected as a programming error
		assertThatNullPointerException().isThrownBy(() -> Result.changed(aggregate, null));
	}

	@Test
	void rejectsAResultWithoutAggregate() {
		// When a result is created without aggregate
		// Then it is rejected as a programming error
		assertThatNullPointerException().isThrownBy(() -> Result.unchanged(null));
	}

	@ValueObjectName("sampleId")
	private static final class SampleId extends Id {

		SampleId(UUID value) {
			super(value);
		}

	}

	private record SampleAggregate(SampleId id, Version version) implements Aggregate<SampleId> {
	}

	private record SampleEvent(Instant occurredAt) implements DomainEvent {
	}

}
