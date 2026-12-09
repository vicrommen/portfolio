package com.vromero.portfolio.shared_kernel.domain.id;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Validations for UUID values, shared by every identifier of the platform.
 */
public final class Uuid {

	private static final int VERSION_4 = 4;

	private Uuid() {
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
