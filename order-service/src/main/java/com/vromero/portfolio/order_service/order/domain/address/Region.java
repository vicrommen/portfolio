package com.vromero.portfolio.order_service.order.domain.address;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.ShortText;

/**
 * Region of an address, such as a Spanish province or a United States state.
 */
@ValueObjectName("region")
public final class Region extends ShortText {

	private Region(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static Region of(String value) {
		return ValueUtils.ofNullable(value, Region::new);
	}

}
