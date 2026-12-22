package com.vromero.portfolio.shared_kernel.utils.mothers.tracing;

import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Object mother of the {@code traceparent} header of the W3C Trace Context, which OpenTelemetry
 * propagates: {@code 00-<trace id>-<parent span id>-<flags>}.
 */
public final class TraceParentMother {

	private TraceParentMother() {
	}

	/** The traceparent of a random sampled trace, as a client that traces its requests sends it. */
	public static String random() {
		return "00-" + randomHex(16) + "-" + randomHex(8) + "-01";
	}

	private static String randomHex(int bytes) {
		byte[] value = new byte[bytes];
		ThreadLocalRandom.current().nextBytes(value);
		value[0] |= 1; // never all zeros, which the specification rejects as an invalid id
		return HexFormat.of().formatHex(value);
	}

}
