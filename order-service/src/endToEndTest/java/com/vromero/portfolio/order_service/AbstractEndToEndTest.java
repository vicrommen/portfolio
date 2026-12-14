package com.vromero.portfolio.order_service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.vromero.portfolio.order_service.utils.containers.ContainerImages;

/**
 * Base class for end-to-end tests (ADR-0051): the whole service on a random port, called through its
 * HTTP API by {@link #client}, with its own infrastructure in shared singleton containers (ADR-0013).
 * External services, when the service calls any, are mocked.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
public abstract class AbstractEndToEndTest {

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

	@Autowired
	protected RestTestClient client;

}
