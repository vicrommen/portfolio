package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import org.springframework.http.HttpStatus;

/**
 * Raised when a parameter of the query string of a search does not follow its syntax, such as a filter
 * without operator, an unknown operator or parameter, or a malformed sort ({@link CriteriaQueryString}).
 * It names the parameter as the client sent it, like any other part of the request of a wrong format
 * (ADR-0046).
 */
public class InvalidQueryParameterException extends ApiException {

	InvalidQueryParameterException(String parameter) {
		super(HttpStatus.BAD_REQUEST, ApiExceptionHandler.INVALID_FORMAT, parameter,
				parameter + " has an invalid format");
	}

}
