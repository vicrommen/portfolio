package com.vromero.portfolio.shared_kernel.domain;

import java.util.UUID;

/**
 * Validations for UUID values, shared by every identifier of the platform.
 */
public final class Uuid {

	private static final int VERSION_4 = 4;

	private Uuid() {
	}

	/**
	 * Converts the text to a UUID. Returns {@code null} for a {@code null} text, so that the caller
	 * reports the missing value.
	 *
	 * @throws InvalidUuidException if the text is not a UUID
	 */
	public static UUID parse(String name, String value) {
		if (value == null) {
			return null;
		}
		try {
			return UUID.fromString(value);
		}
		catch (IllegalArgumentException exception) {
			throw InvalidUuidException.malformed(name, value, exception);
		}
	}

	/**
	 * Rejects the value if its UUID is not version 4, reading its name and UUID from the value itself.
	 *
	 * @throws InvalidUuidException if the UUID is not version 4
	 */
	public static void requireVersion4(Value<UUID> value) {
		if (value.value().version() != VERSION_4) {
			throw InvalidUuidException.notVersion4(value.name(), value.value());
		}
	}

}
