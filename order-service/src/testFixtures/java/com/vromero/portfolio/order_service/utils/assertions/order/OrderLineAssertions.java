package com.vromero.portfolio.order_service.utils.assertions.order;

import java.util.Currency;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.OrderLine;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link OrderLine}.
 */
public final class OrderLineAssertions {

	private OrderLineAssertions() {
	}

	public static void assertHasTotal(String expectedAmount, Currency expectedCurrency, OrderLine actual) {
		TotalAssertions.assertHasAmount(expectedAmount, expectedCurrency, actual.total());
	}

	public static void assertEquals(OrderLine expected, OrderLine actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertNotEquals(OrderLine unexpected, OrderLine actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

}
