package com.vromero.portfolio.shared_kernel.utils.mothers.api.rest;

import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

/** Creates the failures of authentication that Spring Security raises, for tests. */
public final class AuthenticationExceptionMother {

	private AuthenticationExceptionMother() {
	}

	/** A request that reached a protected endpoint without an access token. */
	public static AuthenticationException withoutAccessToken() {
		return new InsufficientAuthenticationException("Full authentication is required to access this resource");
	}

	/** An access token rejected for a reason that the client must not be told, such as its expiration. */
	public static OAuth2AuthenticationException invalidAccessToken() {
		return new InvalidBearerTokenException("Jwt expired at 2026-12-09T10:10:30Z");
	}

}
