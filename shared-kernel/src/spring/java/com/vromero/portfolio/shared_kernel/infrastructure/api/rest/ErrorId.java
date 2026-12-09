package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Identifier of one occurrence of an error, returned in the error response and written to the log,
 * so that a reported error can be found (ADR-0046): {@code E-<UTC timestamp>-<8 hex digits>}, for
 * example {@code E-20261209T101530Z-3f2a9c1b}.
 * <p>
 * Short enough to be read out or pasted in a ticket, sorted by time, and unique in practice: 32
 * random bits within the same second.
 */
final class ErrorId {

	private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
			.withZone(ZoneOffset.UTC);
	private static final HexFormat HEX = HexFormat.of();

	private ErrorId() {
	}

	/** A new identifier, at the current moment of the clock. */
	static String generate(Clock clock) {
		return "E-" + TIMESTAMP.format(clock.instant()) + "-" + HEX.toHexDigits(ThreadLocalRandom.current().nextInt());
	}

}
