package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertUnauthorized;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.AuthenticationExceptionMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.HttpServletRequestMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

class AuthenticationExceptionHandlerTest {

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T10:15:30Z"), ZoneOffset.UTC);

	private final AuthenticationExceptionHandler handler = new AuthenticationExceptionHandler(CLOCK);

	@Test
	void answersARequestWithoutAnAccessTokenAskingForOne() {
		// Given a request that reached a protected endpoint without an access token
		MockHttpServletRequest request = HttpServletRequestMother.get();

		// When its failure is handled
		ResponseEntity<ProblemDetail> response = handler
				.handleAuthenticationRequired(AuthenticationExceptionMother.withoutAccessToken(), request);

		// Then the response is unauthorized, asking for a bearer token
		assertUnauthorized("Bearer", ProblemDetailMother.authenticationRequired(HttpServletRequestMother.PATH),
				response);
	}

	@Test
	void answersAnInvalidAccessTokenWithoutTellingWhy() {
		// Given a request with an access token rejected for a reason that the client must not know
		MockHttpServletRequest request = HttpServletRequestMother.get();

		// When its failure is handled
		ResponseEntity<ProblemDetail> response = handler
				.handleInvalidToken(AuthenticationExceptionMother.invalidAccessToken(), request);

		// Then the response is unauthorized, telling only that the token is invalid
		assertUnauthorized("Bearer error=\"invalid_token\"",
				ProblemDetailMother.invalidAccessToken(HttpServletRequestMother.PATH), response);
	}

}
