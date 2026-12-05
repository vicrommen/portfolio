package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.Address;
import com.vromero.portfolio.order_service.order.domain.CreatedAt;
import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderLines;
import com.vromero.portfolio.order_service.order.domain.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.OrderTotalMismatchException;
import com.vromero.portfolio.order_service.order.domain.Total;
import com.vromero.portfolio.order_service.order.domain.UpdatedAt;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Order}.
 */
public final class OrderAssertions {

	private OrderAssertions() {
	}

	/**
	 * The order is a newly placed one: pending, with the given parts, the total of its lines, no
	 * cancellation reason, and created and updated at the given moment.
	 */
	public static void assertPlaced(CustomerId customerId, OrderLines lines, Address shippingAddress, Instant now,
			Order actual) {
		assertThat(actual.id()).isNotNull();
		assertThat(actual.status()).isEqualTo(OrderStatus.PENDING);
		assertThat(actual.customerId()).isEqualTo(customerId);
		assertThat(actual.lines()).isEqualTo(lines);
		assertThat(actual.total()).isEqualTo(lines.total());
		assertThat(actual.shippingAddress()).isEqualTo(shippingAddress);
		assertThat(actual.cancellationReason()).isNull();
		assertThat(actual.createdAt().value()).isEqualTo(now);
		assertThat(actual.updatedAt().value()).isEqualTo(now);
	}

	/** Both orders are equal, since they have the same identity. */
	public static void assertSameOrder(Order expected, Order actual) {
		assertThat(actual).isEqualTo(expected);
		assertThat(actual).hasSameHashCodeAs(expected);
	}

	public static void assertNotSameOrder(Order unexpected, Order actual) {
		assertThat(actual).isNotEqualTo(unexpected);
	}

	public static void assertHasNoCancellationReason(Order actual) {
		assertThat(actual.cancellationReason()).isNull();
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

	public static void assertRejectedAsTotalMismatch(Total expected, Total actual, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(OrderTotalMismatchException.class, OrderTotalMismatchException.CODE,
				"total must be the total of the lines, " + expected + ", but was " + actual, creation);
	}

	public static void assertRejectedAsUpdatedBeforeCreated(UpdatedAt updatedAt, CreatedAt createdAt,
			ThrowingCallable creation) {
		UpdatedAtAssertions.assertRejectedAsBeforeCreation(updatedAt, createdAt, creation);
	}

}
