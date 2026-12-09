package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

/**
 * Raised when the {@code If-Match} header is not a single strong ETag of a version, such as
 * {@code "3"} (ADR-0048).
 */
public class InvalidIfMatchException extends ApiException {

	public static final String CODE = "if-match.invalid";

	InvalidIfMatchException(String header) {
		super(HttpStatus.BAD_REQUEST, CODE, HttpHeaders.IF_MATCH,
				HttpHeaders.IF_MATCH + " must be a single ETag such as \"3\", but was " + header);
	}

}
