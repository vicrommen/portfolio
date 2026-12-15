package com.vromero.portfolio.order_service.order.domain.address;

import static com.vromero.portfolio.order_service.utils.assertions.order.AddressAssertions.assertEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressAssertions.assertHasNoOptionalParts;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressAssertions.assertNotEquals;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressAssertions.assertRejectedAsInvalidPostalCode;
import static com.vromero.portfolio.order_service.utils.assertions.order.AddressAssertions.assertRejectedAsMissing;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.AddressLine1Mother;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CityMother;
import com.vromero.portfolio.order_service.utils.mothers.order.PostalCodeMother;

class AddressTest {

	@Test
	void acceptsAddressesInEverySupportedCountry() {
		// When addresses are created in Spain, France, the United Kingdom and the United States
		// Then all of them are accepted
		AddressMother.inSpain();
		AddressMother.inFrance();
		AddressMother.inUnitedKingdom();
		AddressMother.inUnitedStates();
	}

	@Test
	void acceptsUnitedStatesZipPlusFour() {
		// Given a ZIP+4 postal code
		PostalCode postalCode = PostalCodeMother.americanZipPlusFour();

		// When an address in the United States is created with it
		// Then it is accepted
		AddressMother.in(ShippingCountry.UNITED_STATES, postalCode);
	}

	@Test
	void acceptsAddressWithoutOptionalParts() {
		// When an address is created without second line and region
		Address address = AddressMother.inSpainWithoutOptionalParts();

		// Then it has neither of them
		assertHasNoOptionalParts(address);
	}

	@Test
	void isEqualWhenAllPartsAreEqual() {
		// Given an address in Spain
		Address address = AddressMother.inSpain();

		// When another one is created with the same parts
		Address sameParts = AddressMother.inSpain();

		// Then both are equal
		assertEquals(address, sameParts);
	}

	@Test
	void isNotEqualWhenAnyPartDiffers() {
		// Given an address in Spain
		Address address = AddressMother.inSpain();

		// When another one only differs in its region
		Address otherRegion = AddressMother.inSpainWithRegion(Region.of("Barcelona"));

		// Then they are not equal
		assertNotEquals(address, otherRegion);
	}

	@Test
	void rejectsPostalCodeOfAnotherFormat() {
		// Given a British postal code
		PostalCode postalCode = PostalCodeMother.british();

		// When an address in Spain is created with it
		// Then it is rejected, because Spain does not accept that postal code
		assertRejectedAsInvalidPostalCode(ShippingCountry.SPAIN, postalCode,
				() -> AddressMother.in(ShippingCountry.SPAIN, postalCode));
	}

	@Test
	void rejectsMissingFirstLine() {
		// When an address is created without first line
		// Then it is rejected
		assertRejectedAsMissing("line1",
				() -> AddressMother.inSpainWith(null, CityMother.random(), PostalCodeMother.spanish()));
	}

	@Test
	void rejectsMissingCity() {
		// When an address is created without city
		// Then it is rejected
		assertRejectedAsMissing("city",
				() -> AddressMother.inSpainWith(AddressLine1Mother.random(), null, PostalCodeMother.spanish()));
	}

	@Test
	void rejectsMissingPostalCode() {
		// When an address is created without postal code
		// Then it is rejected
		assertRejectedAsMissing("postalCode",
				() -> AddressMother.inSpainWith(AddressLine1Mother.random(), CityMother.random(), null));
	}

	@Test
	void rejectsMissingCountry() {
		// When an address is created without country
		// Then it is rejected
		assertRejectedAsMissing("country", () -> AddressMother.in(null, PostalCodeMother.spanish()));
	}

	@Test
	void isCreatedFromTheValuesOfItsParts() {
		// Given the values of the parts of an address, as a caller receives them
		Address expected = AddressMother.inSpain();

		// When an address is created from them
		Address created = fromValuesOf(expected);

		// Then it has every part
		assertEquals(expected, created);
	}

	@Test
	void isCreatedWithoutOptionalPartsFromMissingValues() {
		// Given the values of an address without second line and region
		Address expected = AddressMother.inSpainWithoutOptionalParts();

		// When an address is created from them
		Address created = fromValuesOf(expected);

		// Then it has neither of them
		assertHasNoOptionalParts(created);
	}

	@Test
	void rejectsAMissingValueOfAMandatoryPart() {
		// Given the values of an address
		Address address = AddressMother.inSpain();

		// When it is created without the value of its city
		// Then it is rejected
		assertRejectedAsMissing("city", () -> Address.of(address.line1().value(), null, null, null,
				address.postalCode().value(), address.country().code()));
	}

	private static Address fromValuesOf(Address address) {
		return Address.of(address.line1().value(), valueOf(address.line2()), address.city().value(),
				address.region() == null ? null : address.region().value(), address.postalCode().value(),
				address.country().code());
	}

	private static String valueOf(AddressLine2 line) {
		return line == null ? null : line.value();
	}

}
