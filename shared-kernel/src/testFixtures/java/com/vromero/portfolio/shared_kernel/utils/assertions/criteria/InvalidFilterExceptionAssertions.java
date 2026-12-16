package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.function.Consumer;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.InvalidFilterException;

/**
 * Reusable assertions for {@link InvalidFilterException}: a rejection in a filter, which tells the
 * filter and keeps the code, the name and the reason of its cause.
 */
public final class InvalidFilterExceptionAssertions {

	private InvalidFilterExceptionAssertions() {
	}

	/**
	 * Checks that the action is rejected in the filter of the given field and operator, and that the
	 * rejection it wraps is the one the cause assertion expects. The cause assertion receives an
	 * action that throws that rejection, so the assertions of each kind of rejection are reused (for
	 * example, {@code cause -> assertRejectedAsUnknownFilterField("password", cause)}).
	 */
	public static void assertRejectedInFilter(String field, FilterOperator operator,
			Consumer<ThrowingCallable> causeAssertion, ThrowingCallable action) {
		InvalidFilterException rejected = catchThrowableOfType(InvalidFilterException.class, action);
		assertThat(rejected).as("rejection in a filter").isNotNull();
		assertThat(rejected.filterField()).isEqualTo(field);
		assertThat(rejected.operator()).isEqualTo(operator);
		assertThat(rejected.getCause()).isInstanceOf(InvalidValueException.class);
		InvalidValueException cause = (InvalidValueException) rejected.getCause();
		assertThat(rejected.code()).isEqualTo(cause.code());
		assertThat(rejected.field()).isEqualTo(cause.field());
		assertThat(rejected.reason()).isEqualTo(cause.reason());
		assertThat(rejected).hasMessage("Filter " + field + " " + operator + ": " + cause.getMessage());
		causeAssertion.accept(() -> {
			throw cause;
		});
	}

}
