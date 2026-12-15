package com.vromero.portfolio.order_service.order.domain.address;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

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
 * Immutable; two addresses are equal if all their parts are equal.
 */
public final class Address {

	private static final String LINE1 = "line1";
	private static final String CITY = "city";
	private static final String POSTAL_CODE = "postalCode";
	private static final String COUNTRY = "country";

	private final AddressLine1 line1;
	private final AddressLine2 line2;
	private final City city;
	private final Region region;
	private final PostalCode postalCode;
	private final ShippingCountry country;

	private Address(AddressLine1 line1, AddressLine2 line2, City city, Region region, PostalCode postalCode,
			ShippingCountry country) {
		this.line1 = requireNonNull(ValueUtils.of(LINE1, line1));
		this.line2 = line2;
		this.city = requireNonNull(ValueUtils.of(CITY, city));
		this.region = region;
		this.postalCode = requireNonNull(ValueUtils.of(POSTAL_CODE, postalCode));
		this.country = requireNonNull(ValueUtils.of(COUNTRY, country));
		country.validatePostalCode(postalCode);
	}

	public static Address of(AddressLine1 line1, AddressLine2 line2, City city, Region region, PostalCode postalCode,
			ShippingCountry country) {
		return new Address(line1, line2, city, region, postalCode, country);
	}

	/**
	 * Creates it from the values of its parts, as a caller receives them: every use case that builds an
	 * address from its scalars converts them here, once. {@code line2} and {@code region} are optional
	 * ({@code null} when absent); {@code country} is an ISO 3166-1 alpha-2 code (for example,
	 * {@code ES}). Each part is validated by its value object, and the address validates the whole.
	 */
	public static Address of(String line1, String line2, String city, String region, String postalCode,
			String country) {
		return of(AddressLine1.of(line1), AddressLine2.of(line2), City.of(city), Region.of(region),
				PostalCode.of(postalCode), ShippingCountry.of(country));
	}

	public AddressLine1 line1() {
		return line1;
	}

	public AddressLine2 line2() {
		return line2;
	}

	public City city() {
		return city;
	}

	public Region region() {
		return region;
	}

	public PostalCode postalCode() {
		return postalCode;
	}

	public ShippingCountry country() {
		return country;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof Address address)) {
			return false;
		}
		return line1.equals(address.line1) && Objects.equals(line2, address.line2) && city.equals(address.city)
				&& Objects.equals(region, address.region) && postalCode.equals(address.postalCode)
				&& country == address.country;
	}

	@Override
	public int hashCode() {
		return Objects.hash(line1, line2, city, region, postalCode, country);
	}

	@Override
	public String toString() {
		return "Address[line1=" + line1 + ", line2=" + line2 + ", city=" + city + ", region=" + region
				+ ", postalCode=" + postalCode + ", country=" + country + "]";
	}

}
