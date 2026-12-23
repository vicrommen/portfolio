package com.vromero.portfolio.inventory_service;

import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.JsonAssertions.assertReadAs;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.JsonAssertions.assertRejectedAsWrongType;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import tools.jackson.databind.json.JsonMapper;

/**
 * The JSON mapper of the service applies the JSON types of the APIs (ADR-0053), configured by the shared
 * kernel and tested there. End-to-end tests do not send raw JSON (ADR-0051), so this test only checks
 * that the configuration reaches the mapper that reads the request bodies.
 */
class JacksonConfigurationIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private JsonMapper jsonMapper;

	@Test
	void readsAnIntegerAsAnInteger() {
		// Given a body with an integer where an integer is expected
		String body = """
				{"quantity": 2}
				""";

		// When it is read
		Quantity quantity = jsonMapper.readValue(body, Quantity.class);

		// Then the value is kept
		assertReadAs(new Quantity(2), quantity);
	}

	@Test
	void rejectsADecimalWhereAnIntegerIsExpected() {
		// Given a body with a decimal where an integer is expected
		String body = """
				{"quantity": 1.5}
				""";

		// When it is read
		// Then it is rejected as a value of the wrong type instead of being truncated to 1
		assertRejectedAsWrongType("quantity", () -> jsonMapper.readValue(body, Quantity.class));
	}

	/** A body with an integer member, like the quantity of a movement of stock. */
	private record Quantity(Integer quantity) {
	}

}
