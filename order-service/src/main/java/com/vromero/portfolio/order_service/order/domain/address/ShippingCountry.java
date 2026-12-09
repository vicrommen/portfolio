package com.vromero.portfolio.order_service.order.domain.address;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;

/**
 * Country an order can be shipped to. It is a closed set: a country that is not supported for
 * shipping cannot be represented. Each country knows the format of its postal codes and validates
 * them.
 */
@ValueObjectName(ShippingCountry.NAME)
public enum ShippingCountry {

	SPAIN("ES", "(0[1-9]|[1-4]\\d|5[0-2])\\d{3}"),
	FRANCE("FR", "\\d{5}"),
	UNITED_KINGDOM("GB", "([A-Z]{1,2}\\d[A-Z\\d]?) ?\\d[A-Z]{2}"),
	UNITED_STATES("US", "\\d{5}(-\\d{4})?");

	static final String NAME = "country";

	private final String code;
	private final Pattern postalCodeFormat;

	ShippingCountry(String code, String postalCodeFormat) {
		this.code = code;
		this.postalCodeFormat = Pattern.compile(postalCodeFormat);
	}

	/**
	 * Returns the shipping country with the given ISO 3166-1 alpha-2 code, ignoring case and
	 * surrounding whitespace, or {@code null} if the code is missing (ADR-0016).
	 */
	public static ShippingCountry of(String code) {
		return ValueUtils.ofNullable(code, ShippingCountry::fromCode);
	}

	private static ShippingCountry fromCode(String code) {
		String normalized = ValueUtils.of(NAME, code, TextSize.SHORT).value().toUpperCase(Locale.ROOT);
		return Arrays.stream(values())
				.filter(country -> country.code.equals(normalized))
				.findFirst()
				.orElseThrow(() -> new UnsupportedCountryException(NAME, normalized));
	}

	/** ISO 3166-1 alpha-2 code, for example {@code ES}. */
	public String code() {
		return code;
	}

	/**
	 * Rejects the postal code if it does not have the format used in this country. Every value object
	 * or aggregate that combines a postal code with a country calls it, so the rule and its message
	 * are defined only here.
	 */
	public void validatePostalCode(PostalCode postalCode) {
		if (!postalCodeFormat.matcher(postalCode.value()).matches()) {
			throw InvalidPostalCodeException.notValidFor(postalCode, code);
		}
	}

}
