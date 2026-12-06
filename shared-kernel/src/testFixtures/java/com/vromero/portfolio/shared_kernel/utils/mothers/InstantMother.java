package com.vromero.portfolio.shared_kernel.utils.mothers;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Creates clocks and raw {@link Instant} inputs for tests. Every moment is relative to a fixed
 * clock, so tests do not depend on when they run.
 */
public final class InstantMother {

	private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

	private InstantMother() {
	}

	/** A clock fixed at the moment that tests treat as now. */
	public static Clock fixedClock() {
		return Clock.fixed(NOW, ZoneOffset.UTC);
	}

	public static Instant now() {
		return NOW;
	}

	/** A moment before now with nanoseconds, more precise than the microseconds the domain keeps. */
	public static Instant withNanoseconds() {
		return past().plusNanos(123_456_789);
	}

	public static Instant past() {
		return NOW.minus(Duration.ofDays(1));
	}

	public static Instant future() {
		return NOW.plus(Duration.ofSeconds(1));
	}

}
