package com.vromero.portfolio.shared_kernel.utils.assertions;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Reusable assertions for {@link InvalidValueException}.
 */
public final class InvalidValueExceptionAssertions {

	private InvalidValueExceptionAssertions() {
	}

	/** The creation is refused as a programming error, because the message does not start with the field. */
	public static void assertRejectedAsMessageWithoutField(ThrowingCallable creation) {
		assertThatThrownBy(creation).isInstanceOf(IllegalArgumentException.class);
	}

}
