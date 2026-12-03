package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions.assertRejectedAsNull;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ValidationsTest {

	@Test
	void returnsNonNullValue() {
		// Given a non-null value
		String value = "value";

		// When it is required to be non-null
		String validated = Validations.requireNonNull(Sample.class, value);

		// Then the same value is returned
		assertThat(validated).isSameAs(value);
	}

	@Test
	void rejectsNullValueNamedAfterTheType() {
		// When a null value is required to be non-null
		// Then it is rejected, named after the type
		assertRejectedAsNull(Sample.class, () -> Validations.requireNonNull(Sample.class, null));
	}

	@Test
	void returnsNonNullField() {
		// Given a non-null field value
		String value = "value";

		// When it is required to be non-null
		String validated = Validations.requireNonNull(Sample.class, "field", value);

		// Then the same value is returned
		assertThat(validated).isSameAs(value);
	}

	@Test
	void rejectsNullFieldNamedAfterTheTypeAndField() {
		// When a null field is required to be non-null
		// Then it is rejected, named after the type and the field
		assertRejectedAsNull(Sample.class, "field", () -> Validations.requireNonNull(Sample.class, "field", null));
	}

	private record Sample(String field) {
	}

}
