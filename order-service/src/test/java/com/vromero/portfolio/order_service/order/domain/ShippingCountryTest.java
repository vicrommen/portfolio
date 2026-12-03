package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.order_service.utils.assertions.order.ShippingCountryAssertions.assertValidPostalCode;
import static com.vromero.portfolio.order_service.utils.assertions.order.ShippingCountryAssertions.assertRejectedAsInvalidPostalCode;
import static com.vromero.portfolio.order_service.utils.assertions.order.ShippingCountryAssertions.assertIs;
import static com.vromero.portfolio.order_service.utils.assertions.order.ShippingCountryAssertions.assertRejected;
import static com.vromero.portfolio.order_service.utils.assertions.order.ShippingCountryAssertions.assertRejectedAsUnsupported;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.PostalCodeMother;
import com.vromero.portfolio.order_service.utils.mothers.order.ShippingCountryMother;

class ShippingCountryTest {

	@Test
	void isFoundByCodeIgnoringCaseAndSpaces() {
		// Given a country code in lower case with surrounding spaces
		String code = ShippingCountryMother.lowerCaseCode();

		// When the shipping country is looked up by it
		ShippingCountry country = ShippingCountry.of(code);

		// Then it is Spain
		assertIs(ShippingCountry.SPAIN, country);
	}

	@Test
	void rejectsUnsupportedCountry() {
		// Given the code of a country that orders are not shipped to
		String code = ShippingCountryMother.unsupportedCode();

		// When the shipping country is looked up by it
		// Then it is rejected as unsupported
		assertRejectedAsUnsupported(code, () -> ShippingCountry.of(code));
	}

	@Test
	void rejectsBlankCode() {
		// When the shipping country is looked up by a blank code
		// Then it is rejected as blank
		assertRejected("ShippingCountry must not be blank", () -> ShippingCountry.of(" "));
	}

	@Test
	void validatesPostalCodesInItsOwnFormat() {
		// When each country validates a postal code in its own format
		// Then it is valid
		assertValidPostalCode(PostalCodeMother.spanish(), ShippingCountry.SPAIN);
		assertValidPostalCode(PostalCodeMother.french(), ShippingCountry.FRANCE);
		assertValidPostalCode(PostalCodeMother.british(), ShippingCountry.UNITED_KINGDOM);
		assertValidPostalCode(PostalCodeMother.american(), ShippingCountry.UNITED_STATES);
		assertValidPostalCode(PostalCodeMother.americanZipPlusFour(), ShippingCountry.UNITED_STATES);
	}

	@Test
	void rejectsPostalCodeInAnotherFormat() {
		// Given a British postal code
		PostalCode postalCode = PostalCodeMother.british();

		// When Spain validates it
		// Then it is rejected as invalid for Spain
		assertRejectedAsInvalidPostalCode(ShippingCountry.SPAIN, postalCode,
				() -> ShippingCountry.SPAIN.validatePostalCode(postalCode));
	}

	@Test
	void rejectsSpanishPostalCodeOfNonExistentProvince() {
		// Given a five-digit postal code whose province does not exist
		PostalCode postalCode = PostalCodeMother.invalidForSpain();

		// When Spain validates it
		// Then it is rejected as invalid for Spain
		assertRejectedAsInvalidPostalCode(ShippingCountry.SPAIN, postalCode,
				() -> ShippingCountry.SPAIN.validatePostalCode(postalCode));
	}

}
