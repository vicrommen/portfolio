package com.vromero.portfolio.order_service.order.domain;

import com.vromero.portfolio.shared_kernel.domain.Text;
import com.vromero.portfolio.shared_kernel.domain.TextSize;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;

/**
 * City or town of an address.
 * <p>
 * Invariant: {@link TextSize#SHORT} text (ADR-0025): not blank, within its maximum length and, if
 * single-line, without line breaks. It is stored without surrounding whitespace.
 */
@ValueObjectName("city")
public record City(String value) {

	public static final TextSize SIZE = TextSize.SHORT;

	public City {
		value = Text.require(City.class, value, SIZE);
	}

	public static City of(String value) {
		return new City(value);
	}

	@Override
	public String toString() {
		return value;
	}

}
