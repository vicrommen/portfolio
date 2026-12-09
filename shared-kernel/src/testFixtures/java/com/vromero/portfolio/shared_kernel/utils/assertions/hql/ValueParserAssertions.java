package com.vromero.portfolio.shared_kernel.utils.assertions.hql;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.UnknownValueException;
import com.vromero.portfolio.shared_kernel.domain.id.InvalidUuidException;
import com.vromero.portfolio.shared_kernel.domain.time.InvalidInstantException;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.ValueParser;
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

	/** {@code allowed} is written as the list prints it, for example {@code [ASC, DESC]}. */
	public static void assertRejectedAsUnknown(String name, String allowed, String text, ThrowingCallable parsing) {
		ValueObjectAssertions.assertRejected(UnknownValueException.class, UnknownValueException.CODE, name,
				name + " must be one of " + allowed + ", but was " + text, parsing);
	}

}
