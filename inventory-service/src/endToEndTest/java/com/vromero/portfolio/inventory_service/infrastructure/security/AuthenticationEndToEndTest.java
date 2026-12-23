package com.vromero.portfolio.inventory_service.infrastructure.security;

import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertAnswers;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;
import static org.junit.jupiter.api.Named.named;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.inventory_service.AbstractEndToEndTest;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.Endpoint;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.EndpointMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.security.AccessTokenMother;

/**
 * The checks of security common to every endpoint (ADR-0051), run on every endpoint of the service:
 * a request without an access token, or with one that is not valid, is rejected before it reaches its
 * use case. The use cases do not repeat them.
 * <p>
 * The endpoints are read from Spring MVC, not listed here: a new endpoint is checked without changing
 * this test, so one left open by mistake makes it fail. Only the endpoints of {@link #PUBLIC} answer
 * without a token. The reason of a rejection is not told to the client: every invalid token gets the
 * same answer.
 */
class AuthenticationEndToEndTest extends AbstractEndToEndTest {

	private static final String HEALTH = "/actuator/health";

	/**
	 * Endpoints that answer without an access token, by method and path: the health of the service, for
	 * the probes of the platform. Actuator publishes it with two paths, and the second one is really
	 * {@code /actuator/health/**}, with the wildcard: it is a single endpoint that answers every path
	 * under it, such as {@code /actuator/health/db} or {@code /actuator/health/liveness}.
	 */
	private static final Set<Endpoint> PUBLIC = Set.of(
			new Endpoint(HttpMethod.GET, HEALTH),
			new Endpoint(HttpMethod.GET, HEALTH + "/**"));

	@Autowired
	private ApplicationContext context;

	@TestFactory
	Stream<DynamicTest> everyEndpointRejectsARequestWithoutAnAccessToken() {
		return protectedEndpoints().stream()
				.map(endpoint -> dynamicTest(endpoint.toString(), () -> rejectsWithoutAnAccessToken(endpoint)));
	}

	@TestFactory
	Stream<DynamicTest> everyEndpointRejectsAnInvalidAccessToken() {
		return protectedEndpoints().stream()
				.flatMap(endpoint -> invalidAccessTokens().map(accessToken -> dynamicTest(
						endpoint + " with a token " + accessToken.getName(),
						() -> rejectsAnInvalidAccessToken(endpoint, accessToken.getPayload()))));
	}

	@Test
	void theHealthOfTheServiceAnswersWithoutAnAccessToken() {
		// When the health of the service is requested without an access token
		// Then it answers, for the probes of the platform
		anonymousClient.get().uri(HEALTH).exchange().expectStatus().isOk();
	}

	private void rejectsWithoutAnAccessToken(Endpoint endpoint) {
		// Given a request to the endpoint without an access token
		// When it is sent
		ResponseSpec response = anonymousClient.method(endpoint.method()).uri(endpoint.uri()).exchange();

		// Then it is rejected as unauthenticated, asking for a bearer token
		response.expectHeader().valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
		assertAnswers(ProblemDetailMother.authenticationRequired(endpoint.uri()), response);
	}

	private void rejectsAnInvalidAccessToken(Endpoint endpoint, String accessToken) {
		// Given a request to the endpoint with an access token that is not valid
		// When it is sent
		ResponseSpec response = anonymousClient.method(endpoint.method())
				.uri(endpoint.uri())
				.headers(headers -> headers.setBearerAuth(accessToken))
				.exchange();

		// Then it is rejected as unauthenticated, telling that the token is invalid but not why
		response.expectHeader().valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\"");
		assertAnswers(ProblemDetailMother.invalidAccessToken(endpoint.uri()), response);
	}

	private static Stream<Named<String>> invalidAccessTokens() {
		return Stream.of(
				named("expired", AccessTokenMother.expired(AUDIENCE)),
				named("issued for another audience", AccessTokenMother.random("another-service")),
				named("issued by another issuer", AccessTokenMother.withIssuer(AUDIENCE, "http://another-issuer.test/realms/portfolio")),
				named("that is not an access token (an ID token)", AccessTokenMother.withType(AUDIENCE, "JWT")),
				named("signed with an unknown key", AccessTokenMother.signedWithAnotherKey(AUDIENCE)),
				named("without a signature (algorithm none)", AccessTokenMother.withoutSignature(AUDIENCE)),
				named("signed with HMAC using the public key", AccessTokenMother.signedWithHmacUsingThePublicKey(AUDIENCE)),
				named("that is not a JWT", AccessTokenMother.malformedValue()));
	}

	/**
	 * Every endpoint of the service that needs an access token. Fails if there is none, so that a change
	 * in how they are read cannot leave this test checking nothing.
	 */
	private List<Endpoint> protectedEndpoints() {
		List<Endpoint> endpoints = EndpointMother.allOf(context).stream()
				.filter(endpoint -> !PUBLIC.contains(endpoint))
				.toList();
		assertThat(endpoints).as("endpoints of the service").isNotEmpty();
		return endpoints;
	}

}
