package com.vromero.portfolio.order_service;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

import com.vromero.portfolio.order_service.utils.catalog.CatalogServer;
import com.vromero.portfolio.order_service.utils.containers.ContainerImages;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventReader;
import com.vromero.portfolio.shared_kernel.utils.mothers.security.AccessTokenMother;
import com.vromero.portfolio.shared_kernel.utils.security.JwksServer;

/**
 * Base class for end-to-end tests (ADR-0051): the whole service on a random port, called through its
 * HTTP API by {@link #client} as a new user, or by {@link #anonymousClient} without authentication,
 * with its own infrastructure in shared singleton containers (ADR-0052).
 * External services, when the service calls any, are mocked.
 * <p>
 * The identity provider (Keycloak) is one of them: the access tokens are signed by
 * {@link AccessTokenMother}, and {@link JwksServer} serves their public keys to the service, which
 * validates them as in production.
 * <p>
 * The events published by the use cases are read from the outbox with {@link #outboxEventReader}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(OutboxEventReader.class)
public abstract class AbstractEndToEndTest {

	/** Audience of the access tokens: the name of the service, as its configuration requires. */
	protected static final String AUDIENCE = "order-service";

	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(ContainerImages.POSTGRES);

	private static final JwksServer JWKS = JwksServer.start();

	static {
		Startables.deepStart(POSTGRES).join();
	}

	@DynamicPropertySource
	static void identityProvider(DynamicPropertyRegistry registry) {
		registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> AccessTokenMother.ISSUER);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", JWKS::jwkSetUri);
	}

	/** The catalog, another external service, mocked too. Each test sets what it answers. */
	protected static final CatalogServer CATALOG = CatalogServer.start();

	@DynamicPropertySource
	static void catalog(DynamicPropertyRegistry registry) {
		registry.add("catalog-service.url", CATALOG::url);
	}

	@Autowired
	private JdbcTemplate jdbcTemplate;

	/**
	 * Empties every table, except the history of the migrations (ADR-0052). Called before each test by
	 * the tests that need an empty database, such as those of searches, filters or counts: the other
	 * tests do not clean their data.
	 */
	protected void emptyTheDatabase() {
		List<String> tables = jdbcTemplate.queryForList("""
				SELECT tablename FROM pg_tables
				WHERE schemaname = current_schema() AND tablename <> 'flyway_schema_history'
				""", String.class);
		if (!tables.isEmpty()) {
			jdbcTemplate.execute("TRUNCATE TABLE " + String.join(", ", tables) + " CASCADE");
		}
	}

	/** Reader of the events stored in the outbox. */
	@Autowired
	protected OutboxEventReader outboxEventReader;

	/** Client that sends no access token. */
	@Autowired
	protected RestTestClient anonymousClient;

	/**
	 * Client authenticated as a new user, with the role {@code USER}: every request sends the access
	 * token of a user created for the test. A request that sends its own token replaces it.
	 */
	protected RestTestClient client;

	/** The circuit breakers of the requests to other services. */
	@Autowired
	protected CircuitBreakerRegistry circuitBreakers;

	/** No answer, and a closed circuit breaker without the failures of other tests. */
	@BeforeEach
	void resetTheCatalog() {
		CATALOG.reset();
		circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
	}

	@BeforeEach
	void authenticateAsANewUser() {
		String accessToken = AccessTokenMother.random(AUDIENCE);
		client = anonymousClient.mutate()
				.defaultHeaders(headers -> headers.setBearerAuth(accessToken))
				.build();
	}

}
