package com.vromero.portfolio.shared_kernel.utils.mothers;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Creates raw identifier values for tests, valid and invalid, shared by the mothers of every
 * {@link Id} subclass in the platform.
 */
public final class IdMother {

	private IdMother() {
	}

	public static UUID validValue() {
		return UUID.randomUUID();
	}

	/**
	 * A version 4 UUID that holds the given number, so that the values of several numbers sort as their
	 * numbers, also by their text, as databases sort UUIDs: {@code 00000000-0000-4000-8000-000000000001}.
	 */
	public static UUID numberedValue(int number) {
		return UUID.fromString("00000000-0000-4000-8000-%012d".formatted(number));
	}

	public static UUID nonVersion4Value() {
		return UUID.nameUUIDFromBytes("non-version-4".getBytes(StandardCharsets.UTF_8));
	}

}
