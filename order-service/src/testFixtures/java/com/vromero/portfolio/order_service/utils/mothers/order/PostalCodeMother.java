package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.address.PostalCode;

/**
 * Creates {@link PostalCode} instances and postal code inputs for tests, with a valid example for
 * each supported country.
 */
public final class PostalCodeMother {

	private PostalCodeMother() {
	}

	public static PostalCode spanish() {
		return PostalCode.of("28001");
	}

	public static PostalCode french() {
		return PostalCode.of("75001");
	}

	public static PostalCode british() {
		return PostalCode.of("SW1A 1AA");
	}

	public static PostalCode american() {
		return PostalCode.of("10001");
	}

	public static PostalCode americanZipPlusFour() {
		return PostalCode.of("10001-1234");
	}

	/** A well-formed postal code that is not a valid Spanish one (province 99 does not exist). */
	public static PostalCode invalidForSpain() {
		return PostalCode.of("99001");
	}

	public static String unnormalizedBritishValue() {
		return "  sw1a   1aa ";
	}

	public static String invalidCharactersValue() {
		return "28@01";
	}

	public static String tooLongValue() {
		return "12345678901";
	}

}
