package com.vromero.portfolio.shared_kernel.domain;

import java.util.Objects;

/**
 * Base class of the exceptions raised by the domain. Carries a stable, machine-readable error code
 * in addition to the message.
 */
public abstract class DomainException extends RuntimeException {

	private final String code;

	protected DomainException(String code, String message) {
		super(message);
		this.code = Objects.requireNonNull(code, "code must not be null");
	}

	public String code() {
		return code;
	}

}
