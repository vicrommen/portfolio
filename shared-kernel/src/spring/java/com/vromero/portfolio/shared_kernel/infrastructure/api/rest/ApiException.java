package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.util.Objects;

import org.springframework.http.HttpStatus;

/**
 * Error in how a request uses the HTTP protocol (for example, a missing or malformed header), as
 * opposed to a rejected value or a broken business rule, which are domain exceptions. It is not part
 * of the domain: it is raised by the controllers. Each subclass sets its status, its error code and,
 * when the error is about one part of the request (for example, a header), its name (ADR-0046).
 */
public abstract class ApiException extends RuntimeException {

	private final HttpStatus status;
	private final String code;
	private final String field;

	protected ApiException(HttpStatus status, String code, String message) {
		this(status, code, null, message);
	}

	/** @param field the name of the part of the request that caused the error, such as {@code If-Match} */
	protected ApiException(HttpStatus status, String code, String field, String message) {
		super(message);
		this.status = Objects.requireNonNull(status, "status must not be null");
		this.code = Objects.requireNonNull(code, "code must not be null");
		this.field = field;
	}

	public HttpStatus status() {
		return status;
	}

	public String code() {
		return code;
	}

	/** The name of the part of the request that caused the error, or {@code null} if it is not about one. */
	public String field() {
		return field;
	}

}
