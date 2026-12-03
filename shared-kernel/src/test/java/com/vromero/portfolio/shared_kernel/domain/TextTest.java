package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions.assertRejectedAsMultiLine;
import static com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions.assertRejectedAsTooLong;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

class TextTest {

	@Test
	void stripsSurroundingSpaces() {
		// Given a value with surrounding spaces
		String value = TextMother.withSurroundingSpaces("value");

		// When it is validated
		String validated = Text.require(SampleText.class, value, TextSize.SHORT);

		// Then it is returned without them
		assertThat(validated).isEqualTo("value");
	}

	@ParameterizedTest
	@EnumSource(TextSize.class)
	void acceptsValueOfMaximumLength(TextSize size) {
		// Given a value with exactly the maximum length of the size
		String value = TextMother.ofMaximumLength(size);

		// When it is validated
		String validated = Text.require(SampleText.class, value, size);

		// Then it is accepted unchanged
		assertThat(validated).isEqualTo(value);
	}

	@ParameterizedTest
	@EnumSource(TextSize.class)
	void rejectsValueLongerThanMaximum(TextSize size) {
		// Given a value one character longer than the maximum of the size
		String value = TextMother.tooLongFor(size);

		// When it is validated
		// Then it is rejected as too long, with both lengths
		assertRejectedAsTooLong(SampleText.class, size, size.maxLength() + 1,
				() -> Text.require(SampleText.class, value, size));
	}

	@Test
	void checksLengthAfterStripping() {
		// Given a value of the maximum length surrounded by spaces
		String value = TextMother.withSurroundingSpaces(TextMother.ofMaximumLength(TextSize.SHORT));

		// When it is validated
		String validated = Text.require(SampleText.class, value, TextSize.SHORT);

		// Then it is accepted, since the spaces are not part of the value
		assertThat(validated).hasSize(TextSize.SHORT.maxLength());
	}

	@Test
	void rejectsNullValue() {
		// When a null value is validated
		// Then it is rejected as blank, named after the type
		assertRejectedAsBlank(SampleText.class, () -> Text.require(SampleText.class, null, TextSize.SHORT));
	}

	@Test
	void rejectsBlankValue() {
		// Given a blank value
		String value = TextMother.blank();

		// When it is validated
		// Then it is rejected as blank, named after the type
		assertRejectedAsBlank(SampleText.class, () -> Text.require(SampleText.class, value, TextSize.SHORT));
	}

	@ParameterizedTest
	@EnumSource(value = TextSize.class, names = { "SHORT", "MEDIUM" })
	void rejectsLineBreaksInSingleLineSizes(TextSize size) {
		// Given a value with a line break
		String value = TextMother.multiLine();

		// When it is validated with a single-line size
		// Then it is rejected as multi-line
		assertRejectedAsMultiLine(SampleText.class, () -> Text.require(SampleText.class, value, size));
	}

	@Test
	void acceptsLineBreaksInLongSize() {
		// Given a value with a line break
		String value = TextMother.multiLine();

		// When it is validated with the long size
		String validated = Text.require(SampleText.class, value, TextSize.LONG);

		// Then it is accepted unchanged
		assertThat(validated).isEqualTo(value);
	}

	@ValueObjectName("sample")
	private record SampleText(String value) {
	}

}
