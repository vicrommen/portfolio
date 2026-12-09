package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Region}. Text rules and their messages come from the shared
 * {@link TextAssertions}.
 */
public final class RegionAssertions {

	private RegionAssertions() {
	}

	public static void assertEquals(Region expected, Region actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertHasValue(String expectedValue, Region actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
		assertThat(actual.toString()).isEqualTo(expectedValue);
	}

	public static void assertRejectedAsBlank(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsBlank("region", creation);
	}

	public static void assertRejectedAsTooLong(int actualLength, ThrowingCallable creation) {
		TextAssertions.assertRejectedAsTooLong("region", TextSize.SHORT, actualLength, creation);
	}

	public static void assertRejectedAsMultiLine(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsMultiLine("region", creation);
	}

}
