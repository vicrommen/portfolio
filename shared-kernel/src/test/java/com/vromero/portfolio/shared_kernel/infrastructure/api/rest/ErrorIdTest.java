package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class ErrorIdTest {

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T10:15:30.123Z"), ZoneOffset.UTC);

	@Test
	void hasTheUtcSecondOfTheClockAndEightHexDigits() {
		// When an error id is generated
		String errorId = ErrorId.generate(CLOCK);

		// Then it has the second of the clock in UTC and eight random hex digits
		assertThat(errorId).matches("E-20261209T101530Z-[0-9a-f]{8}");
	}

	@Test
	void differsWithinTheSameSecond() {
		// When two error ids are generated in the same second
		String first = ErrorId.generate(CLOCK);
		String second = ErrorId.generate(CLOCK);

		// Then they are different
		assertThat(first).isNotEqualTo(second);
	}

}
