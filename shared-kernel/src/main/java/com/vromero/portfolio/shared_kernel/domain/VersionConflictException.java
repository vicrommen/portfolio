package com.vromero.portfolio.shared_kernel.domain;

import java.util.Objects;

/**
 * Raised by a write repository when an aggregate cannot be saved because it is not at the version
 * that is stored: another operation changed it since it was loaded, created one with the same id, or
 * it is not stored at all (ADR-0036). The caller has to load the aggregate again and retry.
 * <p>
 * It is neither an invalid value nor a broken business rule: the operation was valid on the state
 * it was given, but that state is no longer the stored one.
 */
public class VersionConflictException extends DomainException {

	public static final String CODE = "aggregate.version-conflict";

	private final Id id;

	public VersionConflictException(Id id) {
		super(CODE, Objects.requireNonNull(id, "id must not be null").name() + " " + id
				+ " is not at its stored version");
		this.id = id;
	}

	/** Identifier of the aggregate that could not be saved. */
	public Id id() {
		return id;
	}

}
