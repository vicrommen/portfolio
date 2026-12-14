package com.vromero.portfolio.order_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

/**
 * The JSON mapper of the service applies the JSON types of the APIs (ADR-0047), configured by the shared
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
		assertThat(quantity.quantity()).isEqualTo(2);
	}

	@Test
	void rejectsADecimalWhereAnIntegerIsExpected() {
		// Given a body with a decimal where an integer is expected
		String body = """
				{"quantity": 1.5}
				""";

		// When it is read
		// Then it is rejected as a value of the wrong type instead of being truncated to 1
		assertThatThrownBy(() -> jsonMapper.readValue(body, Quantity.class))
				.isInstanceOf(MismatchedInputException.class);
	}

	/** A body with an integer member, like the quantity of an order line. */
	private record Quantity(Integer quantity) {
	}

}
