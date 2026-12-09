package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions.assertRejectedAsTooLong;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.domain.text.TextValue;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

class ValueUtilsTest {

	@Test
	void createsANamedValue() {
		// When a named value is created
		Value<Integer> value = ValueUtils.of("quantity", 3);

		// Then it holds the given name and value
		assertThat(value.name()).isEqualTo("quantity");
		assertThat(value.value()).isEqualTo(3);
	}

	@Test
	void appliesNoRulesToANamedValue() {
		// When a named value is created without a value
		Value<Object> value = ValueUtils.of("missing", null);

		// Then it is created, since the rules are applied by whoever validates it
		assertThat(value.value()).isNull();
	}

	@Test
	void createsANormalizedNamedText() {
		// Given a text with surrounding spaces
		String text = TextMother.withSurroundingSpaces("value");

		// When a named text is created from it
		TextValue value = ValueUtils.of("field", text, TextSize.SHORT);

		// Then it holds the given name and the text without the spaces
		assertThat(value.name()).isEqualTo("field");
		assertThat(value.value()).isEqualTo("value");
	}

	@Test
	void rejectsABlankNamedText() {
		// Given a blank text
		String text = TextMother.blank();

		// When a named text is created from it
		// Then it is rejected as blank, named after the given name
		assertRejectedAsBlank("field", () -> ValueUtils.of("field", text, TextSize.SHORT));
	}

	@Test
	void rejectsANamedTextLongerThanItsSize() {
		// Given a text longer than the short size
		String text = TextMother.tooLongFor(TextSize.SHORT);

		// When a named text of the short size is created from it
		// Then it is rejected as too long
		assertRejectedAsTooLong("field", TextSize.SHORT, text.length(),
				() -> ValueUtils.of("field", text, TextSize.SHORT));
	}

}
