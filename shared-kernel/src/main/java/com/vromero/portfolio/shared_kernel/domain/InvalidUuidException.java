package com.vromero.portfolio.shared_kernel.domain;

import java.util.UUID;

/**
 * Raised when a UUID is not valid for the platform: it is not a version 4 (random) UUID.
 */
public class InvalidUuidException extends InvalidValueException {

	public static final String CODE = "value.invalid-uuid";

	private InvalidUuidException(String message) {
		super(CODE, message);
	}

	/** The UUID is not version 4. */
	public static InvalidUuidException notVersion4(String name, UUID value) {
		return new InvalidUuidException(
				name + " must be a version 4 UUID, but was version " + value.version() + ": " + value);
	}

}
