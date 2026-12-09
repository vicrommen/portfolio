package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.util.Objects;

import org.springframework.http.HttpStatus;

/**
 * Error in how a request uses the HTTP protocol (for example, a missing or malformed header), as
 * opposed to a rejected value or a broken business rule, which are domain exceptions. It is not part
 * of the domain: it is raised by the controllers. Each subclass sets its status and its error code
 * (ADR-0046).
 */
public abstract class ApiException extends RuntimeException {

	private final HttpStatus status;
	private final String code;

	protected ApiException(HttpStatus status, String code, String message) {
		super(message);
		this.status = Objects.requireNonNull(status, "status must not be null");
		this.code = Objects.requireNonNull(code, "code must not be null");
	}

	public HttpStatus status() {
		return status;
	}

	public String code() {
		return code;
	}

}
