package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.vromero.portfolio.shared_kernel.domain.time.InstantValue;

/**
 * Reusable assertions for any {@link InstantValue} subclass.
 */
public final class InstantValueAssertions {

	private InstantValueAssertions() {
	}

	/** The value holds the given moment truncated to microseconds. */
	public static void assertCreatedFromTruncated(Instant moment, InstantValue actual) {
		assertThat(actual.value()).isEqualTo(moment.truncatedTo(ChronoUnit.MICROS));
		assertThat(actual.value().getNano() % 1_000).isZero();
	}

}
