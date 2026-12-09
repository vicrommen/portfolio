package com.vromero.portfolio.shared_kernel.domain.id;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a UUID is not valid for the platform: it is not a version 4 (random) UUID, or its text
 * is not a UUID.
 */
public class InvalidUuidException extends InvalidValueException {

	public static final String CODE = "value.invalid-uuid";

	private InvalidUuidException(String name, String message) {
		super(CODE, name, message);
	}

	/** The text is not a UUID. */
	public static InvalidUuidException malformed(String name, String text) {
		return new InvalidUuidException(name, name + " must be a UUID, but was " + text);
	}

	/** The UUID is not version 4. */
	public static InvalidUuidException notVersion4(String name, UUID value) {
		return new InvalidUuidException(name,
				name + " must be a version 4 UUID, but was version " + value.version() + ": " + value);
	}

}
