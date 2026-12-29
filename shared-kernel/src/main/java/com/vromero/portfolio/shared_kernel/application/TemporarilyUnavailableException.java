package com.vromero.portfolio.shared_kernel.application;

import java.util.Objects;

/**
 * Raised when something that a use case needs from outside cannot answer now, such as another
 * microservice. Neither the request nor the use case is wrong: nothing was changed, and the same request
 * can be sent again later. There is one subclass per kind of dependency, each with its own code.
 */
public abstract class TemporarilyUnavailableException extends RuntimeException {

	private final String code;

	/**
	 * @param code stable, machine-readable code, as those of the domain exceptions
	 * @param message shown to the client, so it never tells the technical cause
	 * @param cause the technical cause, only for the log
	 */
	protected TemporarilyUnavailableException(String code, String message, Throwable cause) {
		super(message, cause);
		this.code = Objects.requireNonNull(code, "code must not be null");
	}

	public String code() {
		return code;
	}

}
