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

	public static UUID nonVersion4Value() {
		return UUID.nameUUIDFromBytes("non-version-4".getBytes(StandardCharsets.UTF_8));
	}

}
