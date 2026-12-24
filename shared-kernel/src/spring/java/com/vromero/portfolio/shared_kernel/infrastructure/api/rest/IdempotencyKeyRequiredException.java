package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import org.springframework.http.HttpStatus;

/**
 * Raised when a request does not send the {@code Idempotency-Key} header to an endpoint that needs it
 * to recognize a repeated operation.
 */
public class IdempotencyKeyRequiredException extends ApiException {

	public static final String CODE = "idempotency-key.required";

	IdempotencyKeyRequiredException() {
		super(HttpStatus.BAD_REQUEST, CODE, IdempotencyKeys.HEADER, IdempotencyKeys.HEADER
				+ " is required: send a new UUID for each operation, and the same one to retry it");
	}

}
