package com.vromero.portfolio.order_service.infrastructure.security;

import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.vromero.portfolio.order_service.order.application.place.PlaceOrder;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.place.PlaceOrderController;
import com.vromero.portfolio.order_service.utils.containers.ContainerImages;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiRestAutoConfiguration;
import com.vromero.portfolio.shared_kernel.infrastructure.security.ApiSecurityAutoConfiguration;
import com.vromero.portfolio.shared_kernel.infrastructure.time.ClockAutoConfiguration;
import com.vromero.portfolio.shared_kernel.utils.security.PortfolioRealmContainer;
import com.vromero.portfolio.shared_kernel.utils.security.RealmUser;

/**
 * The access tokens that Keycloak issues with the realm of the Compose environment are accepted by the
 * service, and their subject ({@code sub}) reaches the use cases as the customer.
 * <p>
 * Exception to ADR-0013: it does not extend {@code AbstractIntegrationTest}. It tests the security of
 * the API against a real Keycloak, its own container, with the use case mocked behind the controller,
 * so it starts neither the database nor the rest of the application: only the controller and the
 * security, error responses and clock that the shared kernel gives every microservice. {@code POST /api/v1/orders} is the
 * endpoint used, because it is the one that reads the subject of the token. Rejections of invalid
 * tokens, which Keycloak does not issue, are tested by the end-to-end tests.
 */
@WebMvcTest(PlaceOrderController.class)
@ImportAutoConfiguration({ ClockAutoConfiguration.class, ApiRestAutoConfiguration.class,
		ApiSecurityAutoConfiguration.class })
@AutoConfigureRestTestClient
class KeycloakAccessTokenIntegrationTest {

	private static final PortfolioRealmContainer KEYCLOAK = new PortfolioRealmContainer(ContainerImages.KEYCLOAK);

	static {
		KEYCLOAK.start();
	}

	@DynamicPropertySource
	static void keycloak(DynamicPropertyRegistry registry) {
		registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", KEYCLOAK::issuerUri);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", KEYCLOAK::jwkSetUri);
	}

	@MockitoBean
	private PlaceOrder placeOrder;

	/** Bound to MockMvc, with the JSON policy of the service (ADR-0053). */
	@Autowired
	private RestTestClient client;

	static Stream<Arguments> tokens() {
		return Stream.of(
				arguments(named("a user", KEYCLOAK.accessTokenOf(RealmUser.ALICE)), RealmUser.ALICE.id()),
				arguments(named("an administrator", KEYCLOAK.accessTokenOf(RealmUser.ADMIN)), RealmUser.ADMIN.id()),
				arguments(named("a service (client credentials)", KEYCLOAK.accessTokenOfPortfolioService()),
						RealmUser.PORTFOLIO_SERVICE_ACCOUNT_ID));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("tokens")
	void placesTheOrderOfTheSubjectOfTheToken(String accessToken, UUID subject) {
		// Given the use case places the order
		given(placeOrder.place(any(), anyList(), any(), any(), any(), any(), any(), any()))
				.willReturn(OrderMother.random());

		// When an order is placed with an access token issued by Keycloak
		// Then it is accepted
		client.post()
				.uri("/api/v1/orders")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(PlaceOrderRequestMother.random())
				.exchange()
				.expectStatus().isCreated();

		// And the customer of the order is the subject of the token
		verify(placeOrder).place(eq(subject), anyList(), any(), any(), any(), any(), any(), any());
	}

	@Test
	void rejectsARequestWithoutAToken() {
		// When an order is placed without an access token
		// Then it is rejected as unauthenticated
		client.post()
				.uri("/api/v1/orders")
				.contentType(MediaType.APPLICATION_JSON)
				.body(PlaceOrderRequestMother.random())
				.exchange()
				.expectStatus().isUnauthorized();

		// And the use case is not called
		verifyNoInteractions(placeOrder);
	}

}
