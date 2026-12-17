package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.time.Clock;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Translates the failures of authentication into the standard error response (ADR-0046), with the
 * {@code WWW-Authenticate} header of a bearer token (RFC 6750):
 * <ul>
 * <li>A request without an access token is a 401, {@value #AUTHENTICATION_REQUIRED}.</li>
 * <li>A request with an access token that is not valid (expired, for another audience, from another
 * issuer, of another type, with a wrong signature or malformed) is a 401, {@value #INVALID_TOKEN}. The
 * reason is not told to the client, which could use it to forge a token: it is only logged, with the
 * error id.</li>
 * </ul>
 * Authentication fails in the filters of Spring Security, before Spring MVC: they hand the failure to
 * this handler through the {@code AuthenticationEntryPoint} of the shared kernel. It runs before
 * {@link ApiExceptionHandler}, whose handler for any exception would otherwise answer them with a 500.
 * Only registered in the microservices that are OAuth 2.0 resource servers.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthenticationExceptionHandler {

	static final String AUTHENTICATION_REQUIRED = "authentication.required";
	static final String INVALID_TOKEN = "authentication.invalid-token";

	private static final String BEARER = "Bearer";
	private static final String INVALID_BEARER = "Bearer error=\"invalid_token\"";

	private final Problems problems;

	/** @param clock the clock that stamps the error ids */
	public AuthenticationExceptionHandler(Clock clock) {
		this.problems = new Problems(clock);
	}

	/** An access token was sent, but it is not valid. */
	@ExceptionHandler(OAuth2AuthenticationException.class)
	ResponseEntity<ProblemDetail> handleInvalidToken(OAuth2AuthenticationException exception,
			HttpServletRequest request) {
		return unauthorized(INVALID_BEARER, problems.of(HttpStatus.UNAUTHORIZED, INVALID_TOKEN,
				"The access token is not valid: request a new one", request, exception));
	}

	/** No access token was sent. */
	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<ProblemDetail> handleAuthenticationRequired(AuthenticationException exception,
			HttpServletRequest request) {
		return unauthorized(BEARER, problems.of(HttpStatus.UNAUTHORIZED, AUTHENTICATION_REQUIRED,
				"An access token is required: send it in the Authorization header as Bearer <token>", request,
				exception));
	}

	private static ResponseEntity<ProblemDetail> unauthorized(String challenge, ProblemDetail problem) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.header(HttpHeaders.WWW_AUTHENTICATE, challenge)
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(problem);
	}

}
