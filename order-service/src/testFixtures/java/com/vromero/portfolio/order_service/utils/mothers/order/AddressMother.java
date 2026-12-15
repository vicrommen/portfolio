package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine1;
import com.vromero.portfolio.order_service.order.domain.address.City;
import com.vromero.portfolio.order_service.order.domain.address.PostalCode;
import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.order_service.order.domain.address.ShippingCountry;

/**
 * Creates {@link Address} instances for tests, one per supported country, built from the mothers
 * of its parts.
 */
public final class AddressMother {

	private AddressMother() {
	}

	public static Address random() {
		return inSpain();
	}

	public static Address inSpain() {
		return Address.of(AddressLine1Mother.random(), AddressLine2Mother.random(), CityMother.random(),
				RegionMother.random(), PostalCodeMother.spanish(), ShippingCountry.SPAIN);
	}

	public static Address inFrance() {
		return Address.of(AddressLine1.of("10 Rue de Rivoli"), null, City.of("Paris"), null,
				PostalCodeMother.french(), ShippingCountry.FRANCE);
	}

	public static Address inUnitedKingdom() {
		return Address.of(AddressLine1.of("10 Downing Street"), null, City.of("London"), null,
				PostalCodeMother.british(), ShippingCountry.UNITED_KINGDOM);
	}

	public static Address inUnitedStates() {
		return Address.of(AddressLine1.of("350 Fifth Avenue"), null, City.of("New York"), Region.of("NY"),
				PostalCodeMother.american(), ShippingCountry.UNITED_STATES);
	}

	/** The Spanish address without its optional parts. */
	public static Address inSpainWithoutOptionalParts() {
		return Address.of(AddressLine1Mother.random(), null, CityMother.random(), null, PostalCodeMother.spanish(),
				ShippingCountry.SPAIN);
	}

	/** An address with the Spanish street and city in the given country and postal code. */
	public static Address in(ShippingCountry country, PostalCode postalCode) {
		return Address.of(AddressLine1Mother.random(), null, CityMother.random(), null, postalCode, country);
	}

	/** The Spanish address with a different region. */
	public static Address inSpainWithRegion(Region region) {
		Address address = inSpain();
		return Address.of(address.line1(), address.line2(), address.city(), region, address.postalCode(),
				address.country());
	}

	/** The Spanish address with the given mandatory parts, for scenarios about missing parts. */
	public static Address inSpainWith(AddressLine1 line1, City city, PostalCode postalCode) {
		return Address.of(line1, null, city, null, postalCode, ShippingCountry.SPAIN);
	}

}
