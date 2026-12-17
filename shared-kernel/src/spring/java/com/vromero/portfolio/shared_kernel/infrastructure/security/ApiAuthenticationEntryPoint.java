package com.vromero.portfolio.shared_kernel.infrastructure.security;

import java.io.IOException;
import java.util.Objects;

import org.springframework.http.HttpHeaders;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Answers a request that failed authentication (no access token, or one that is not valid) with the
 * standard error response of the APIs (ADR-0046).
 * <p>
 * Authentication fails in the filters of Spring Security, which never reach the exception handlers of
 * Spring MVC: this entry point hands the failure to them through the {@link HandlerExceptionResolver}
 * of Spring MVC, so the error is answered, identified and logged like any other (ADR-0064). If no
 * handler answers it, the response is a bare 401 with the bearer challenge.
 */
public final class ApiAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final HandlerExceptionResolver handlerExceptionResolver;

	/** @param handlerExceptionResolver the bean {@code handlerExceptionResolver} of Spring MVC */
	public ApiAuthenticationEntryPoint(HandlerExceptionResolver handlerExceptionResolver) {
		this.handlerExceptionResolver = Objects.requireNonNull(handlerExceptionResolver,
				"handlerExceptionResolver must not be null");
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException {
		ModelAndView handled = handlerExceptionResolver.resolveException(request, response, null, exception);
		if (handled == null) {
			response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
		}
	}

}
