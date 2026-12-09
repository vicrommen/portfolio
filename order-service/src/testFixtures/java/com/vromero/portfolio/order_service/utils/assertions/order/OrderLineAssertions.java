package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Currency;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.line.ConflictingOrderLinesException;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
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

	public static void assertHasQuantity(int expectedQuantity, OrderLine actual) {
		QuantityAssertions.assertHasValue(expectedQuantity, actual.quantity());
	}

	public static void assertRejectedAsConflicting(OrderLine line, OrderLine other, ThrowingCallable merge) {
		ValueObjectAssertions.assertRejected(ConflictingOrderLinesException.class, ConflictingOrderLinesException.CODE, "lines",
				"lines of product " + line.productId() + " must have the same productName and unitPrice to be merged: "
						+ line.productName() + " at " + line.unitPrice() + " and " + other.productName() + " at "
						+ other.unitPrice(),
				merge);
	}

	public static void assertRejectedAsOtherProduct(ThrowingCallable merge) {
		assertThatThrownBy(merge).isInstanceOf(IllegalArgumentException.class);
	}

}
