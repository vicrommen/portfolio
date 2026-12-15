package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertRejected;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class InvalidValueExceptionTest {

	private static final String CODE = "value.sample";
	private static final String REASON = "must be a sample";

	@Test
	void composesItsMessageFromItsFieldAndItsReason() {
		// Given a rejected value
		InvalidValueException exception = new InvalidValueException(CODE, "quantity", REASON);

		// When it is thrown
		// Then its message is its field followed by its reason
		assertRejected(InvalidValueException.class, CODE, "quantity", "quantity must be a sample", () -> {
			throw exception;
		});
	}

	@Test
	void namesTheRejectedValueInAnotherWay() {
		// Given a rejected value
		InvalidValueException exception = new InvalidValueException(CODE, "price", REASON);

		// When its message is composed with another name
		String message = exception.messageNaming("unitPrice");

		// Then the other name is followed by the reason
		assertThat(message).isEqualTo("unitPrice must be a sample");
	}

	@Test
	void nestsTheRejectedValueInAnotherOne() {
		// Given a rejected quantity
		InvalidValueException exception = new InvalidValueException(CODE, "quantity", REASON);

		// When it is placed in the second line
		exception.nestIn("lines[1]");

		// Then its field and its message name the quantity of that line, keeping its type and code
		assertRejected(InvalidValueException.class, CODE, "lines[1].quantity", "lines[1].quantity must be a sample",
				() -> {
					throw exception;
				});
	}

	@Test
	void nestsTheRejectedValueSeveralLevels() {
		// Given a rejected quantity, placed in the second line
		InvalidValueException exception = new InvalidValueException(CODE, "quantity", REASON);
		exception.nestIn("lines[1]");

		// When the line is placed in the first order
		exception.nestIn("orders[0]");

		// Then the outermost value comes first
		assertRejected(InvalidValueException.class, CODE, "orders[0].lines[1].quantity",
				"orders[0].lines[1].quantity must be a sample", () -> {
					throw exception;
				});
	}

	@Test
	void keepsTheReasonWhenNested() {
		// Given a rejected quantity
		InvalidValueException exception = new InvalidValueException(CODE, "quantity", REASON);

		// When it is placed in the second line
		exception.nestIn("lines[1]");

		// Then its reason does not change
		assertThat(exception.reason()).isEqualTo(REASON);
	}

}
