package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.InvalidValueExceptionAssertions.assertRejectedAsMessageWithoutField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions.assertRejectedAsNull;

import org.junit.jupiter.api.Test;

class InvalidValueExceptionTest {

	@Test
	void nestsTheRejectedValueInAnotherOne() {
		// Given a missing quantity
		InvalidValueException exception = new RequiredValueException("quantity");

		// When it is placed in the second line
		exception.nestIn("lines[1]");

		// Then its field and its message name the quantity of that line, keeping its type and code
		assertRejectedAsNull("lines[1].quantity", () -> {
			throw exception;
		});
	}

	@Test
	void nestsTheRejectedValueSeveralLevels() {
		// Given a missing quantity, placed in the second line
		InvalidValueException exception = new RequiredValueException("quantity");
		exception.nestIn("lines[1]");

		// When the line is placed in the first order
		exception.nestIn("orders[0]");

		// Then the outermost value comes first
		assertRejectedAsNull("orders[0].lines[1].quantity", () -> {
			throw exception;
		});
	}

	@Test
	void refusesAMessageThatDoesNotStartWithTheField() {
		// When an exception is created with a message that does not name its field first
		// Then it is refused, since the field could not be nested in another value
		assertRejectedAsMessageWithoutField(() -> new InvalidValueException("value.sample", "quantity",
				"the quantity must not be null"));
	}

}
