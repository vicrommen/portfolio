package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNotEquals;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Locale;

import com.vromero.portfolio.shared_kernel.domain.text.BlankValueException;

import org.junit.jupiter.api.Test;

class ValueTest {

	@Test
	void storesTheNormalizedValue() {
		// When a value is created from a lower case text
		UpperCaseValue value = new UpperCaseValue("abc");

		// Then it holds the normalized text
		assertThat(value.value()).isEqualTo("ABC");
	}

	@Test
	void validatesTheNormalizedValue() {
		// When a value is created from a text that is only valid once normalized
		UpperCaseValue value = new UpperCaseValue("abc");

		// Then it is accepted, since validation reads the stored, normalized value
		assertThat(value.value()).isEqualTo("ABC");
	}

	@Test
	void rejectsAnInvalidValueOnConstruction() {
		// When a value that breaks its rule is created
		// Then the construction fails with the error of the rule
		assertThatThrownBy(() -> new UpperCaseValue("")).isInstanceOf(BlankValueException.class);
	}

	@Test
	void isEqualWhenTypeAndValueAreEqual() {
		// Given a value
		UpperCaseValue value = new UpperCaseValue("abc");

		// When another one of the same type is created with the same value
		UpperCaseValue sameValue = new UpperCaseValue("ABC");

		// Then both are equal
		assertEquals(value, sameValue);
	}

	@Test
	void isNotEqualToAnotherTypeWithTheSameValue() {
		// Given a value
		UpperCaseValue value = new UpperCaseValue("ABC");

		// When a value of another type is created with the same value
		OtherValue otherType = new OtherValue("ABC");

		// Then they are not equal
		assertNotEquals(value, otherType);
	}

	@Test
	void isRepresentedByItsValue() {
		// When a value is converted to text
		String text = new UpperCaseValue("abc").toString();

		// Then the text is the value
		assertThat(text).isEqualTo("ABC");
	}

	@Test
	void isNamedAfterItsAnnotation() {
		// When the name of a value is read
		String name = new UpperCaseValue("abc").name();

		// Then it is the public name declared in its annotation
		assertThat(name).isEqualTo("upperCase");
	}

	@ValueObjectName("upperCase")
	private static final class UpperCaseValue extends Value<String> {

		private UpperCaseValue(String value) {
			super(value);
		}

		@Override
		protected String normalize(String value) {
			return value.toUpperCase(Locale.ROOT);
		}

		@Override
		protected void validate() {
			if (value().isEmpty()) {
				throw new BlankValueException(name());
			}
			if (!value().equals(value().toUpperCase(Locale.ROOT))) {
				throw new IllegalStateException("validate() must receive the normalized value");
			}
		}

	}

	@ValueObjectName("other")
	private static final class OtherValue extends Value<String> {

		private OtherValue(String value) {
			super(value);
		}

		@Override
		protected void validate() {
			// No rules.
		}

	}

}
