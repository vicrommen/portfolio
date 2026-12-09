package com.vromero.portfolio.order_service.order.domain.address;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.MediumText;

/**
 * One free-format line of the street part of an address, such as the street and number, or the floor and door. Free format works for every country, unlike separate street, number and door fields.
 */
@ValueObjectName("addressLine")
public final class AddressLine extends MediumText {

	private AddressLine(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static AddressLine of(String value) {
		return ValueUtils.ofNullable(value, AddressLine::new);
	}

}
