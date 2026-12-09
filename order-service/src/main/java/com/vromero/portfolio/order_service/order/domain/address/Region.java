package com.vromero.portfolio.order_service.order.domain.address;

import com.vromero.portfolio.shared_kernel.domain.ShortText;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;

/**
 * Region of an address, such as a Spanish province or a United States state.
 */
@ValueObjectName("region")
public final class Region extends ShortText {

	private Region(String value) {
		super(value);
	}

	public static Region of(String value) {
		return new Region(value);
	}

}
