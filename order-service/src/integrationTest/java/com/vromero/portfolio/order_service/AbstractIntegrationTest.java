package com.vromero.portfolio.order_service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.vromero.portfolio.order_service.utils.containers.ContainerImages;

/**
 * Base class for integration and end-to-end tests.
 * <p>
 * Containers are singletons: they are started once per JVM in a static initializer and shared by
 * every subclass and every Spring test context, even when subclasses use different configurations
 * (mocks, properties, profiles). They are not tied to the lifecycle of a test class or a Spring
 * context; Testcontainers (Ryuk) removes them when the JVM exits.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(ContainerImages.POSTGRES);

	static {
		Startables.deepStart(POSTGRES).join();
	}

	/**
	 * An identity provider that does not exist, only for the application to start: it validates access
	 * tokens, so it needs to know where they come from. These tests send no token to its API, so nothing
	 * is ever requested from this address.
	 */
	private static final String UNUSED_ISSUER = "http://identity-provider.unused/realms/portfolio";

	@DynamicPropertySource
	static void identityProvider(DynamicPropertyRegistry registry) {
		registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> UNUSED_ISSUER);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
				() -> UNUSED_ISSUER + "/protocol/openid-connect/certs");
	}

	/** A catalog that does not exist either, only for the application to start: these tests never call it. */
	@DynamicPropertySource
	static void catalog(DynamicPropertyRegistry registry) {
		registry.add("catalog-service.url", () -> "http://catalog-service.unused");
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

}
