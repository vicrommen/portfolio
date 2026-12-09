package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Currency;
import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link OrderLines}. The generic list and amount rules come from the shared
 * assertions.
 */
public final class OrderLinesAssertions {

	private static final String NAME = "lines";

	private OrderLinesAssertions() {
	}

	public static void assertContainsExactly(List<OrderLine> expected, OrderLines actual) {
		assertThat(actual.value()).containsExactlyElementsOf(expected);
	}

	public static void assertHasTotal(String expectedAmount, Currency expectedCurrency, OrderLines actual) {
		TotalAssertions.assertHasAmount(expectedAmount, expectedCurrency, actual.total());
	}

	public static void assertCannotBeModified(OrderLines actual) {
		assertThatThrownBy(() -> actual.value().clear()).isInstanceOf(UnsupportedOperationException.class);
	}

	public static void assertEquals(OrderLines expected, OrderLines actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertRejectedAsNull(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(NAME, creation);
	}

	public static void assertRejectedAsEmpty(ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsEmpty(NAME, creation);
	}

	public static void assertRejectedAsNullLine(int index, ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsNullElement(NAME, index, creation);
	}

	public static void assertRejectedAsMixedCurrencies(Currency expected, Currency actual, ThrowingCallable creation) {
		TotalAssertions.assertRejectedAsCurrencyMismatch(expected, actual, creation);
	}

	public static void assertRejectedAsConflicting(OrderLine line, OrderLine other, ThrowingCallable creation) {
		OrderLineAssertions.assertRejectedAsConflicting(line, other, creation);
	}

}
