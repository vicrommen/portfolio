package com.vromero.portfolio.order_service.order.infrastructure.catalog.rest;

import java.io.IOException;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.AbstractOAuth2TokenAuthenticationToken;

/**
 * Sends each request with the access token of the request being served, so that the other microservice
 * knows the same user. The token must be meant for it too (its {@code aud} claim, ADR-0073).
 * <p>
 * The token is read from the security context of the thread: the client must be called in the thread that
 * serves the request, or in a task that keeps its context ({@code spring.task.execution.propagate-context}).
 */
class AccessTokenForwardingInterceptor implements ClientHttpRequestInterceptor {

	@Override
	public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
			throws IOException {
		request.getHeaders().setBearerAuth(accessToken());
		return execution.execute(request, body);
	}

	private static String accessToken() {
		if (SecurityContextHolder.getContext()
				.getAuthentication() instanceof AbstractOAuth2TokenAuthenticationToken<?> authentication) {
			return authentication.getToken().getTokenValue();
		}
		throw new IllegalStateException("There is no access token to forward in this thread");
	}

}
