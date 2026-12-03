package com.vromero.portfolio.order_service.order.domain;

import java.util.Locale;
import java.util.regex.Pattern;

import com.vromero.portfolio.shared_kernel.domain.Text;
import com.vromero.portfolio.shared_kernel.domain.TextSize;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;

/**
 * Postal code, in the format of any country.
 * <p>
 * Invariant: the value has between 2 and 10 characters, made of letters, digits, spaces and
 * hyphens. It is normalized to upper case with single spaces, so {@code " sw1a  1aa"} and
 * {@code "SW1A 1AA"} are the same postal code. Whether it is valid for a specific country is
 * checked by {@link Address}, which knows the country.
 */
@ValueObjectName("postalCode")
public record PostalCode(String value) {

	private static final Pattern ALLOWED = Pattern.compile("[A-Z0-9 -]{2,10}");

	public PostalCode {
		value = Text.require(PostalCode.class, value, TextSize.SHORT).replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
		if (!ALLOWED.matcher(value).matches()) {
			throw new IllegalArgumentException("PostalCode is not a valid postal code: " + value);
		}
	}

	public static PostalCode of(String value) {
		return new PostalCode(value);
	}

	@Override
	public String toString() {
		return value;
	}

}
