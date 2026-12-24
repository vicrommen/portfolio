package com.vromero.portfolio.inventory_service.infrastructure.security;

import static org.junit.jupiter.api.Named.named;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.vromero.portfolio.inventory_service.stock.application.adjust.AdjustStocks;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.adjust.AdjustStocksController;
import com.vromero.portfolio.inventory_service.utils.containers.ContainerImages;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.api.rest.adjust.AdjustStocksRequestMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiRestAutoConfiguration;
import com.vromero.portfolio.shared_kernel.infrastructure.security.ApiSecurityAutoConfiguration;
import com.vromero.portfolio.shared_kernel.infrastructure.time.ClockAutoConfiguration;
import com.vromero.portfolio.shared_kernel.utils.security.PortfolioRealmContainer;
import com.vromero.portfolio.shared_kernel.utils.security.RealmUser;

/**
 * The access tokens that Keycloak issues with the realm of the Compose environment are accepted by the
 * service.
 * <p>
 * Exception to ADR-0013: it does not extend {@code AbstractIntegrationTest}. It tests the security of
 * the API against a real Keycloak, its own container, with the use case mocked behind the controller,
 * so it starts neither the database nor the rest of the application: only the controller and the
 * security, error responses and clock that the shared kernel gives every microservice. No use case reads
 * the user of the token, so only its acceptance is checked. Rejections of invalid tokens, which Keycloak
 * does not issue, are tested by the end-to-end tests.
 */
@WebMvcTest(AdjustStocksController.class)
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
	private AdjustStocks adjustStocks;

	/** Bound to MockMvc, with the JSON policy of the service (ADR-0053). */
	@Autowired
	private RestTestClient client;

	static Stream<Named<String>> tokens() {
		return Stream.of(
				named("a user", KEYCLOAK.accessTokenOf(RealmUser.ALICE)),
				named("an administrator", KEYCLOAK.accessTokenOf(RealmUser.ADMIN)),
				named("a service (client credentials)", KEYCLOAK.accessTokenOfPortfolioService()));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("tokens")
	void acceptsATokenIssuedByKeycloak(String accessToken) {
		// Given the use case adjusts the stocks
		given(adjustStocks.adjust(any(), anyMap())).willReturn(List.of(StockMother.random()));

		// When they are adjusted with an access token issued by Keycloak
		// Then the request is accepted
		client.post()
				.uri("/api/v1/stocks/adjustments")
				.headers(headers -> headers.setBearerAuth(accessToken))
				.header("Idempotency-Key", StockMovementIdMother.validValue().toString())
				.contentType(MediaType.APPLICATION_JSON)
				.body(AdjustStocksRequestMother.random())
				.exchange()
				.expectStatus().isOk();
	}

	@Test
	void rejectsARequestWithoutAToken() {
		// When stocks are adjusted without an access token
		// Then it is rejected as unauthenticated
		client.post()
				.uri("/api/v1/stocks/adjustments")
				.header("Idempotency-Key", StockMovementIdMother.validValue().toString())
				.contentType(MediaType.APPLICATION_JSON)
				.body(AdjustStocksRequestMother.random())
				.exchange()
				.expectStatus().isUnauthorized();

		// And the use case is not called
		verifyNoInteractions(adjustStocks);
	}

}
