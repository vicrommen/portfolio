package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions.assertRejectedAsNull;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ValidationsTest {

	@Test
	void returnsNonNullField() {
		// Given a non-null field value
		String value = "value";

		// When it is required to be non-null
		String validated = Validations.requireNonNull(ValueUtils.of("field", value));

		// Then the same value is returned
		assertThat(validated).isSameAs(value);
	}

	@Test
	void rejectsNullFieldNamedAfterTheField() {
		// When a null field is required to be non-null
		// Then it is rejected, named after the field
		assertRejectedAsNull("field", () -> Validations.requireNonNull(ValueUtils.of("field", null)));
	}

}
