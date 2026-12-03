package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

/**
 * Postal address an order can be shipped to. Composite value object: every part is a value object
 * that protects its own invariants, and the address only protects the ones that involve several
 * parts, telling the parts to validate them.
 * <p>
 * Invariants:
 * <ul>
 * <li>{@code line1}, city, postal code and country are mandatory; {@code line2} and region are
 * optional ({@code null} when absent).</li>
 * <li>The postal code has the format used in its country, as validated by the country.</li>
 * </ul>
 */
public record Address(AddressLine line1, AddressLine line2, City city, Region region, PostalCode postalCode,
		ShippingCountry country) {

	private static final String LINE1 = "line1";
	private static final String CITY = "city";
	private static final String POSTAL_CODE = "postalCode";
	private static final String COUNTRY = "country";

	public Address {
		requireNonNull(LINE1, line1);
		requireNonNull(CITY, city);
		requireNonNull(POSTAL_CODE, postalCode);
		requireNonNull(COUNTRY, country);
		country.validatePostalCode(postalCode);
	}

}
