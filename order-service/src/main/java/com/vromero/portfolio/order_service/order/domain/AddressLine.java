package com.vromero.portfolio.order_service.order.domain;

import com.vromero.portfolio.shared_kernel.domain.Text;
import com.vromero.portfolio.shared_kernel.domain.TextSize;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;

/**
 * One free-format line of the street part of an address, such as the street and number, or the floor and door. Free format works for every country, unlike separate street, number and door fields.
 * <p>
 * Invariant: {@link TextSize#MEDIUM} text (ADR-0025): not blank, within its maximum length and, if
 * single-line, without line breaks. It is stored without surrounding whitespace.
 */
@ValueObjectName("addressLine")
public record AddressLine(String value) {

	public static final TextSize SIZE = TextSize.MEDIUM;

	public AddressLine {
		value = Text.require(AddressLine.class, value, SIZE);
	}

	public static AddressLine of(String value) {
		return new AddressLine(value);
	}

	@Override
	public String toString() {
		return value;
	}

}
