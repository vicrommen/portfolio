package com.vromero.portfolio.shared_kernel.domain;

import java.util.UUID;

/**
 * Raised when a value is not a valid UUID for the platform: its text is not a UUID, or it is not a
 * version 4 (random) UUID.
 */
public class InvalidUuidException extends InvalidValueException {

	public static final String CODE = "value.invalid-uuid";

	private InvalidUuidException(String message, Throwable cause) {
		super(CODE, message);
		initCause(cause);
	}

	/** The text is not a UUID. */
	public static InvalidUuidException malformed(String name, String value, Throwable cause) {
		return new InvalidUuidException(name + " is not a valid UUID: " + value, cause);
	}

	/** The UUID is not version 4. */
	public static InvalidUuidException notVersion4(String name, UUID value) {
		return new InvalidUuidException(
				name + " must be a version 4 UUID, but was version " + value.version() + ": " + value, null);
	}

}
