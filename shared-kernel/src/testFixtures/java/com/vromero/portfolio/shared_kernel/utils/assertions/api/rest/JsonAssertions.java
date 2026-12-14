package com.vromero.portfolio.shared_kernel.utils.assertions.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Reusable assertions for the JSON that a REST API reads and writes (ADR-0053).
 */
public final class JsonAssertions {

	private JsonAssertions() {
	}

	/** The value was written as exactly the expected JSON. */
	public static void assertWrittenAs(String expectedJson, String actualJson) {
		assertThat(actualJson).isEqualTo(expectedJson);
	}

	/** The JSON was read as the expected value, with the same members and the same decimals. */
	public static void assertReadAs(Object expected, Object actual) {
		assertThat(actual).isEqualTo(expected);
		assertThat(actual).hasSameHashCodeAs(expected);
	}

	/**
	 * Reading the JSON is rejected as a value of the wrong type at the given member, the error that
	 * the API answers naming its JSON path (ADR-0046).
	 */
	public static void assertRejectedAsWrongType(String expectedMember, ThrowingCallable reading) {
		MismatchedInputException exception = catchThrowableOfType(MismatchedInputException.class, reading);
		assertThat(exception).isNotNull();
		assertThat(exception.getPath()).last()
				.extracting(DatabindException.Reference::getPropertyName)
				.isEqualTo(expectedMember);
	}

}
