package com.vromero.portfolio.order_service.order.domain;

import com.vromero.portfolio.shared_kernel.domain.Text;
import com.vromero.portfolio.shared_kernel.domain.TextSize;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;

/**
 * Region of an address, such as a Spanish province or a United States state.
 * <p>
 * Invariant: {@link TextSize#SHORT} text (ADR-0025): not blank, within its maximum length and, if
 * single-line, without line breaks. It is stored without surrounding whitespace.
 */
@ValueObjectName("region")
public record Region(String value) {

	public static final TextSize SIZE = TextSize.SHORT;

	public Region {
		value = Text.require(Region.class, value, SIZE);
	}

	public static Region of(String value) {
		return new Region(value);
	}

	@Override
	public String toString() {
		return value;
	}

}
