package com.vromero.portfolio.order_service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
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

	@Autowired
	private JdbcTemplate jdbcTemplate;

	/**
	 * Empties every table, except the history of the migrations (ADR-0013). Called before each test by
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
