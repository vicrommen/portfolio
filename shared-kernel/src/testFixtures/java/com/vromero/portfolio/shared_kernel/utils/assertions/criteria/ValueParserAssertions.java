package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.ValueParser;
import com.vromero.portfolio.shared_kernel.domain.id.InvalidUuidException;
import com.vromero.portfolio.shared_kernel.domain.money.InvalidCurrencyException;
import com.vromero.portfolio.shared_kernel.domain.number.InvalidDecimalException;
import com.vromero.portfolio.shared_kernel.domain.number.InvalidIntegerException;
import com.vromero.portfolio.shared_kernel.domain.time.InvalidInstantException;
import com.vromero.portfolio.shared_kernel.utils.assertions.EnumsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for the texts a {@link ValueParser} cannot read. The expected messages are
 * defined here once.
 */
public final class ValueParserAssertions {

	private ValueParserAssertions() {
	}

	public static void assertRejectedAsMalformedUuid(String name, String text, ThrowingCallable parsing) {
		ValueObjectAssertions.assertRejected(InvalidUuidException.class, InvalidUuidException.CODE, name,
				name + " must be a UUID, but was " + text, parsing);
	}

	public static void assertRejectedAsMalformedInstant(String name, String text, ThrowingCallable parsing) {
		ValueObjectAssertions.assertRejected(InvalidInstantException.class, InvalidInstantException.CODE, name,
				name + " must be an ISO-8601 instant, such as 2026-01-01T00:00:00Z, but was " + text, parsing);
	}

	public static void assertRejectedAsMalformedInteger(String name, String text, ThrowingCallable parsing) {
		ValueObjectAssertions.assertRejected(InvalidIntegerException.class, InvalidIntegerException.CODE, name,
				name + " must be an integer between -2147483648 and 2147483647, but was " + text, parsing);
	}

	public static void assertRejectedAsMalformedDecimal(String name, String text, ThrowingCallable parsing) {
		ValueObjectAssertions.assertRejected(InvalidDecimalException.class, InvalidDecimalException.CODE, name,
				name + " must be a decimal in plain notation, such as 12.50, but was " + text, parsing);
	}

	public static void assertRejectedAsInvalidCurrency(String name, String text, ThrowingCallable parsing) {
		ValueObjectAssertions.assertRejected(InvalidCurrencyException.class, InvalidCurrencyException.CODE, name,
				name + " must be an ISO 4217 currency code, such as EUR, but was " + text, parsing);
	}

	/** {@code allowed} is written as the list prints it, for example {@code [ASC, DESC]}. */
	public static void assertRejectedAsUnknown(String name, String allowed, String text, ThrowingCallable parsing) {
		EnumsAssertions.assertRejectedAsUnknown(name, allowed, text, parsing);
	}

}
