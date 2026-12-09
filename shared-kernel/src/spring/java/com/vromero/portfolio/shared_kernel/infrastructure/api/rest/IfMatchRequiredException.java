package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

/**
 * Raised when a request that changes a resource does not send the {@code If-Match} header: every
 * change must say which version of the resource the client read (ADR-0048).
 */
public class IfMatchRequiredException extends ApiException {

	public static final String CODE = "if-match.required";

	IfMatchRequiredException() {
		super(HttpStatus.PRECONDITION_REQUIRED, CODE, HttpHeaders.IF_MATCH,
				HttpHeaders.IF_MATCH + " is required: send the ETag of the resource as you read it");
	}

}
