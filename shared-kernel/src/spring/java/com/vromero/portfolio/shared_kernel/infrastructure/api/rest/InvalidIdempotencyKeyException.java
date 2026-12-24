package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import org.springframework.http.HttpStatus;

/** Raised when the {@code Idempotency-Key} header is not a UUID. */
public class InvalidIdempotencyKeyException extends ApiException {

	public static final String CODE = "idempotency-key.invalid";

	InvalidIdempotencyKeyException(String header) {
		super(HttpStatus.BAD_REQUEST, CODE, IdempotencyKeys.HEADER,
				IdempotencyKeys.HEADER + " must be a UUID, but was " + header);
	}

}
