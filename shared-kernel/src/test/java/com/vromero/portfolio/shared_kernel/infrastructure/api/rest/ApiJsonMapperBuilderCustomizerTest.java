package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

class ApiJsonMapperBuilderCustomizerTest {

	private static final JsonMapper MAPPER = mapper();

	@Test
	void writesADecimalAsAStringInPlainNotation() {
		// Given a body with decimals, one of them with an exponent
		Body body = new Body(new BigDecimal("12.50"), 2, "Keyboard", true);
		Body large = new Body(new BigDecimal("1E+3"), 2, "Keyboard", true);

		// When they are written
		String json = MAPPER.writeValueAsString(body);
		String largeJson = MAPPER.writeValueAsString(large);

		// Then each decimal is a string with its decimals, without an exponent
		assertThat(json).isEqualTo("{\"amount\":\"12.50\",\"quantity\":2,\"name\":\"Keyboard\",\"active\":true}");
		assertThat(largeJson).contains("\"amount\":\"1000\"");
	}

	@Test
	void readsEveryValueFromItsJsonType() {
		// Given a body with a value of the expected JSON type for each member
		String json = """
				{"amount": "12.50", "quantity": 2, "name": "Keyboard", "active": true}
				""";

		// When it is read
		Body body = MAPPER.readValue(json, Body.class);

		// Then every value is kept, the decimal with its decimals
		assertThat(body).isEqualTo(new Body(new BigDecimal("12.50"), 2, "Keyboard", true));
	}

	@Test
	void ignoresUnknownMembers() {
		// Given a body with a member that the request does not have
		String json = """
				{"amount": "12.50", "quantity": 2, "name": "Keyboard", "active": true, "note": "x"}
				""";

		// When it is read
		Body body = MAPPER.readValue(json, Body.class);

		// Then the member is ignored
		assertThat(body.name()).isEqualTo("Keyboard");
	}

	@ParameterizedTest(name = "{0}")
	@CsvSource(delimiter = '|', textBlock = """
			a decimal as a number        | {"amount": 12.50}     | amount
			a decimal that is not one    | {"amount": "twelve"}  | amount
			an integer as a string       | {"quantity": "2"}     | quantity
			an integer with decimals     | {"quantity": 1.5}     | quantity
			an integer as a boolean      | {"quantity": true}    | quantity
			a text as an integer         | {"name": 123}         | name
			a text as a decimal number   | {"name": 1.5}         | name
			a text as a boolean          | {"name": true}        | name
			a boolean as a string        | {"active": "true"}    | active
			a boolean as an integer      | {"active": 1}         | active
			""")
	void rejectsAValueOfAnotherJsonTypeNamingItsMember(String scenario, String json, String expectedMember) {
		// Given a body with a value of another JSON type
		// When it is read
		MismatchedInputException exception = catchThrowableOfType(MismatchedInputException.class,
				() -> MAPPER.readValue(json, Body.class));

		// Then it is rejected as a value of the wrong type, at the member that has it
		assertThat(exception).as(scenario).isNotNull();
		assertThat(exception.getPath()).last().extracting(reference -> reference.getPropertyName())
				.isEqualTo(expectedMember);
	}

	private static JsonMapper mapper() {
		JsonMapper.Builder builder = JsonMapper.builder();
		new ApiJsonMapperBuilderCustomizer().customize(builder);
		return builder.build();
	}

	/** A body with a member of each JSON type. */
	private record Body(BigDecimal amount, Integer quantity, String name, Boolean active) {
	}

}
