package com.vromero.portfolio.shared_kernel.utils.mothers;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import com.vromero.portfolio.shared_kernel.domain.time.InvalidInstantException;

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

	/**
	 * A moment the given hours before {@link #past()}, the moment at which the mothers update what they
	 * create, so that it can be the creation moment of something updated then.
	 */
	public static Instant hoursBeforePast(int hours) {
		return past().minus(Duration.ofHours(hours));
	}

	public static Instant future() {
		return NOW.plus(Duration.ofSeconds(1));
	}

	/**
	 * The instant written in the text, rejecting a malformed text as the domain does, named after the
	 * given name. It reads instants like the parsers of the white lists ({@code ValueParser.instant}),
	 * without a value object, so it can stand in for them in tests ({@code InstantMother::parse}).
	 *
	 * @throws InvalidInstantException if the text is not an ISO-8601 instant
	 */
	public static Instant parse(String name, String text) {
		try {
			return Instant.parse(text);
		}
		catch (DateTimeParseException malformed) {
			throw new InvalidInstantException(name, text);
		}
	}

}
