package com.vromero.portfolio.order_service.order.domain.address;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.MediumText;

/**
 * First free-format line of the street part of an address, usually the street and number. Free format
 * works for every country, unlike separate street, number and door fields. It is a type of its own,
 * not shared with {@link AddressLine2}, so that each line has its own public name and they cannot be
 * swapped.
 */
@ValueObjectName("line1")
public final class AddressLine1 extends MediumText {

	private AddressLine1(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static AddressLine1 of(String value) {
		return ValueUtils.ofNullable(value, AddressLine1::new);
	}

}
