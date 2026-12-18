package com.vromero.portfolio.shared_kernel.domain.id;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Generation and validations of UUID values, shared by every identifier of the platform.
 */
public final class Uuid {

	private static final int VERSION_4 = 4;

	private Uuid() {
	}

	/**
	 * A new version 4 (random) UUID: the kind of UUID of every identifier of the platform. Every new
	 * identifier is generated here, so they are all of the same kind.
	 */
	public static UUID generate() {
		return UUID.randomUUID();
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
