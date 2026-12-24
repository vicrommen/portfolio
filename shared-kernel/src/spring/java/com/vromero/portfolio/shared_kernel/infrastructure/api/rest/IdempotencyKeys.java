package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.util.UUID;

/**
 * Reads the {@value #HEADER} header: the id that a client gives to an operation, so that repeating the
 * request with the same key does not apply it twice. The key is a UUID, passed to the application
 * service, which recognizes a repeated operation by it.
 */
public final class IdempotencyKeys {

	/** Name of the header, which Spring does not define. */
	public static final String HEADER = "Idempotency-Key";

	private IdempotencyKeys() {
	}

	/**
	 * The key of an operation, from the header of its request. Only its format is checked: the domain
	 * decides which UUIDs are valid ids.
	 *
	 * @param header the value of the {@value #HEADER} header, or {@code null} if it was not sent
	 * @throws IdempotencyKeyRequiredException if the header was not sent
	 * @throws InvalidIdempotencyKeyException if the header is not a UUID
	 */
	public static UUID fromHeader(String header) {
		if (header == null) {
			throw new IdempotencyKeyRequiredException();
		}
		try {
			return UUID.fromString(header.strip());
		}
		catch (IllegalArgumentException exception) {
			throw new InvalidIdempotencyKeyException(header);
		}
	}

}
