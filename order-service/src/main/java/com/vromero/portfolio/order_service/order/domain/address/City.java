package com.vromero.portfolio.order_service.order.domain.address;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.text.ShortText;

/**
 * City or town of an address.
 */
@ValueObjectName("city")
public final class City extends ShortText {

	private City(String value) {
		super(value);
	}

	public static City of(String value) {
		return new City(value);
	}

}
