package com.vromero.portfolio.order_service.order.domain.address;

import static com.vromero.portfolio.order_service.utils.assertions.order.PostalCodeAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.PostalCodeAssertions.assertHasValue;
import static com.vromero.portfolio.order_service.utils.assertions.order.PostalCodeAssertions.assertRejectedAsBlank;
import static com.vromero.portfolio.order_service.utils.assertions.order.PostalCodeAssertions.assertRejectedAsMalformed;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.PostalCodeMother;

class PostalCodeTest {

	@Test
	void normalizesCaseAndSpaces() {
		// Given a British postal code in lower case with extra spaces
		String value = PostalCodeMother.unnormalizedBritishValue();

		// When a PostalCode is created from it
		PostalCode postalCode = PostalCode.of(value);

		// Then it holds the upper case value with single spaces
		assertHasValue("SW1A 1AA", postalCode);
	}

	@Test
	void isEqualWhenValuesAreEqualAfterNormalization() {
		// Given a British postal code written without normalization
		PostalCode unnormalized = PostalCode.of(PostalCodeMother.unnormalizedBritishValue());

		// When it is compared with the normalized one
		PostalCode normalized = PostalCodeMother.british();

		// Then both are equal
		assertEquals(normalized, unnormalized);
	}

	@Test
	void rejectsBlankValue() {
		// When a PostalCode is created from a blank string
		// Then it is rejected as blank
		assertRejectedAsBlank(() -> PostalCode.of(" "));
	}

	@Test
	void rejectsInvalidCharacters() {
		// Given a postal code with characters that no country uses
		String value = PostalCodeMother.invalidCharactersValue();

		// When a PostalCode is created from it
		// Then it is rejected as invalid
		assertRejectedAsMalformed(value, () -> PostalCode.of(value));
	}

	@Test
	void rejectsTooLongValue() {
		// Given a postal code longer than any country uses
		String value = PostalCodeMother.tooLongValue();

		// When a PostalCode is created from it
		// Then it is rejected as invalid
		assertRejectedAsMalformed(value, () -> PostalCode.of(value));
	}

}
