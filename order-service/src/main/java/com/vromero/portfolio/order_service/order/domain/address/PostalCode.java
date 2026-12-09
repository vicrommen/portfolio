package com.vromero.portfolio.order_service.order.domain.address;

import java.util.Locale;
import java.util.regex.Pattern;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.ShortText;

/**
 * Postal code, in the format of any country.
 * <p>
 * Invariant: a short text of between 2 and 10 characters, made of letters, digits, spaces and
 * hyphens. It is normalized to upper case with single spaces, so {@code " sw1a  1aa"} and
 * {@code "SW1A 1AA"} are the same postal code. Whether it is valid for a specific country is
 * checked by {@link ShippingCountry}.
 */
@ValueObjectName("postalCode")
public final class PostalCode extends ShortText {

	private static final Pattern ALLOWED = Pattern.compile("[A-Z0-9 -]{2,10}");

	private PostalCode(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static PostalCode of(String value) {
		return ValueUtils.ofNullable(value, PostalCode::new);
	}

	@Override
	protected String normalize(String value) {
		String stripped = super.normalize(value);
		return stripped == null ? null : stripped.replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
	}

	@Override
	protected void validate() {
		super.validate();
		if (!ALLOWED.matcher(value()).matches()) {
			throw InvalidPostalCodeException.malformed(this);
		}
	}

}
