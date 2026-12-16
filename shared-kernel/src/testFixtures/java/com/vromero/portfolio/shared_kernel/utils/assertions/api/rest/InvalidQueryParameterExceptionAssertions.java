package com.vromero.portfolio.shared_kernel.utils.assertions.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.http.HttpStatus;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.InvalidQueryParameterException;

/**
 * Reusable assertions for {@link InvalidQueryParameterException}.
 */
public final class InvalidQueryParameterExceptionAssertions {

	private InvalidQueryParameterExceptionAssertions() {
	}

	/**
	 * The action rejects the query parameter, named as the client sent it, as a bad request of an invalid
	 * format.
	 */
	public static void assertRejectedAsInvalidFormat(String parameter, ThrowingCallable action) {
		assertThatExceptionOfType(InvalidQueryParameterException.class)
				.isThrownBy(action)
				.withMessage(parameter + " has an invalid format")
				.satisfies(exception -> {
					assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
					assertThat(exception.code()).isEqualTo("request.invalid-format");
					assertThat(exception.field()).isEqualTo(parameter);
				});
	}

}
