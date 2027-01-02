package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderTotalMismatchException;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.event.OrderCancellationRequested;
import com.vromero.portfolio.order_service.order.domain.event.OrderCancelled;
import com.vromero.portfolio.order_service.order.domain.event.OrderConfirmed;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.order.domain.event.OrderPlaced;
import com.vromero.portfolio.order_service.order.domain.event.OrderRejected;
import com.vromero.portfolio.order_service.order.domain.event.ShippingAddressChanged;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.Total;
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatusNotAllowedException;
import com.vromero.portfolio.order_service.order.domain.status.RejectionReason;
import com.vromero.portfolio.order_service.order.domain.timestamp.CreatedAt;
import com.vromero.portfolio.order_service.order.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Order}.
 */
public final class OrderAssertions {

	private OrderAssertions() {
	}

	/**
	 * The order is a newly placed one: pending, without a version, with the given parts, the total of
	 * its lines, no reasons, and created and updated at the given moment.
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
		assertThat(actual.rejectionReason()).isNull();
		assertThat(actual.createdAt().value()).isEqualTo(now);
		assertThat(actual.updatedAt().value()).isEqualTo(now);
		assertThat(actual.version()).isNull();
	}

	/**
	 * The order is a newly placed one as stored: of the given customer, pending, at its first version,
	 * with the given lines and shipping address, the total of its lines, no reasons, and created and
	 * updated at the same moment.
	 */
	public static void assertStoredAsPlaced(CustomerId customerId, OrderLines lines, Address shippingAddress,
			Order actual) {
		assertThat(actual.customerId()).isEqualTo(customerId);
		assertThat(actual.status()).isEqualTo(OrderStatus.PENDING);
		assertThat(actual.lines()).isEqualTo(lines);
		assertThat(actual.total()).isEqualTo(lines.total());
		assertThat(actual.shippingAddress()).isEqualTo(shippingAddress);
		assertThat(actual.cancellationReason()).isNull();
		assertThat(actual.rejectionReason()).isNull();
		assertThat(actual.updatedAt().value()).isEqualTo(actual.createdAt().value());
		assertThat(actual.version().value()).isZero();
	}

	/** The result is a change whose event records that the order was placed, with its data. */
	public static void assertPlacedEvent(Result<Order, OrderEvent> actual) {
		Order order = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(OrderPlaced.class);
		OrderPlaced event = (OrderPlaced) actual.event().orElseThrow();
		assertThat(event.orderId()).isEqualTo(order.id());
		assertThat(event.customerId()).isEqualTo(order.customerId());
		assertThat(event.lines()).isEqualTo(order.lines());
		assertThat(event.total()).isEqualTo(order.total());
		assertThat(event.shippingAddress()).isEqualTo(order.shippingAddress());
		assertThat(event.occurredAt()).isEqualTo(order.updatedAt().value());
	}

	/**
	 * The result holds the order with the new shipping address, updated at the given moment, based on
	 * the expected version, and every other part as in the original order.
	 */
	public static void assertShippingAddressChanged(Order original, Version expectedVersion,
			Address newShippingAddress, Instant now, Result<Order, OrderEvent> actual) {
		Order changed = actual.value();
		assertThat(changed.shippingAddress()).isEqualTo(newShippingAddress);
		assertThat(changed.updatedAt().value()).isEqualTo(now);
		assertThat(changed.id()).isEqualTo(original.id());
		assertThat(changed.customerId()).isEqualTo(original.customerId());
		assertThat(changed.status()).isEqualTo(original.status());
		assertThat(changed.lines()).isEqualTo(original.lines());
		assertThat(changed.total()).isEqualTo(original.total());
		assertThat(changed.cancellationReason()).isEqualTo(original.cancellationReason());
		assertThat(changed.rejectionReason()).isEqualTo(original.rejectionReason());
		assertThat(changed.createdAt()).isEqualTo(original.createdAt());
		assertThat(changed.version()).isEqualTo(expectedVersion);
	}

	/** The result is a change whose event records the new shipping address of the order. */
	public static void assertShippingAddressChangedEvent(Result<Order, OrderEvent> actual) {
		Order order = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(ShippingAddressChanged.class);
		ShippingAddressChanged event = (ShippingAddressChanged) actual.event().orElseThrow();
		assertThat(event.orderId()).isEqualTo(order.id());
		assertThat(event.shippingAddress()).isEqualTo(order.shippingAddress());
		assertThat(event.occurredAt()).isEqualTo(order.updatedAt().value());
	}

	/**
	 * The result holds the order confirmed, updated at the given moment, and every other part as in
	 * the original order.
	 */
	public static void assertConfirmed(Order original, Instant now, Result<Order, OrderEvent> actual) {
		Order confirmed = actual.value();
		assertThat(confirmed.status()).isEqualTo(OrderStatus.CONFIRMED);
		assertThat(confirmed.updatedAt().value()).isEqualTo(now);
		assertThat(confirmed.id()).isEqualTo(original.id());
		assertThat(confirmed.customerId()).isEqualTo(original.customerId());
		assertThat(confirmed.lines()).isEqualTo(original.lines());
		assertThat(confirmed.total()).isEqualTo(original.total());
		assertThat(confirmed.shippingAddress()).isEqualTo(original.shippingAddress());
		assertThat(confirmed.cancellationReason()).isEqualTo(original.cancellationReason());
		assertThat(confirmed.rejectionReason()).isEqualTo(original.rejectionReason());
		assertThat(confirmed.createdAt()).isEqualTo(original.createdAt());
		assertThat(confirmed.version()).isEqualTo(original.version());
	}

	/** The result is a change whose event records the confirmation of the order. */
	public static void assertConfirmedEvent(Result<Order, OrderEvent> actual) {
		Order order = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(OrderConfirmed.class);
		OrderConfirmed event = (OrderConfirmed) actual.event().orElseThrow();
		assertThat(event.orderId()).isEqualTo(order.id());
		assertThat(event.occurredAt()).isEqualTo(order.updatedAt().value());
	}

	/**
	 * The result holds the order rejected for the given reason, updated at the given moment, and
	 * every other part as in the original order.
	 */
	public static void assertOrderRejected(Order original, RejectionReason reason, Instant now,
			Result<Order, OrderEvent> actual) {
		Order rejected = actual.value();
		assertThat(rejected.status()).isEqualTo(OrderStatus.REJECTED);
		assertThat(rejected.rejectionReason()).isEqualTo(reason);
		assertThat(rejected.updatedAt().value()).isEqualTo(now);
		assertThat(rejected.id()).isEqualTo(original.id());
		assertThat(rejected.customerId()).isEqualTo(original.customerId());
		assertThat(rejected.lines()).isEqualTo(original.lines());
		assertThat(rejected.total()).isEqualTo(original.total());
		assertThat(rejected.shippingAddress()).isEqualTo(original.shippingAddress());
		assertThat(rejected.cancellationReason()).isEqualTo(original.cancellationReason());
		assertThat(rejected.createdAt()).isEqualTo(original.createdAt());
		assertThat(rejected.version()).isEqualTo(original.version());
	}

	/** The result is a change whose event records the rejection of the order and its reason. */
	public static void assertOrderRejectedEvent(Result<Order, OrderEvent> actual) {
		Order order = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(OrderRejected.class);
		OrderRejected event = (OrderRejected) actual.event().orElseThrow();
		assertThat(event.orderId()).isEqualTo(order.id());
		assertThat(event.rejectionReason()).isEqualTo(order.rejectionReason());
		assertThat(event.occurredAt()).isEqualTo(order.updatedAt().value());
	}

	/**
	 * The result holds the order with its cancellation requested for the given reason, updated at the
	 * given moment, based on the expected version, and every other part as in the original order.
	 */
	public static void assertCancellationRequested(Order original, Version expectedVersion,
			CancellationReason reason, Instant now, Result<Order, OrderEvent> actual) {
		Order requested = actual.value();
		assertThat(requested.status()).isEqualTo(OrderStatus.CANCELLATION_REQUESTED);
		assertThat(requested.cancellationReason()).isEqualTo(reason);
		assertThat(requested.updatedAt().value()).isEqualTo(now);
		assertThat(requested.id()).isEqualTo(original.id());
		assertThat(requested.customerId()).isEqualTo(original.customerId());
		assertThat(requested.lines()).isEqualTo(original.lines());
		assertThat(requested.total()).isEqualTo(original.total());
		assertThat(requested.shippingAddress()).isEqualTo(original.shippingAddress());
		assertThat(requested.rejectionReason()).isEqualTo(original.rejectionReason());
		assertThat(requested.createdAt()).isEqualTo(original.createdAt());
		assertThat(requested.version()).isEqualTo(expectedVersion);
	}

	/** The result is a change whose event records the requested cancellation and its reason. */
	public static void assertCancellationRequestedEvent(Result<Order, OrderEvent> actual) {
		Order order = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(OrderCancellationRequested.class);
		OrderCancellationRequested event = (OrderCancellationRequested) actual.event().orElseThrow();
		assertThat(event.orderId()).isEqualTo(order.id());
		assertThat(event.cancellationReason()).isEqualTo(order.cancellationReason());
		assertThat(event.occurredAt()).isEqualTo(order.updatedAt().value());
	}

	/**
	 * The result holds the order cancelled, updated at the given moment, and every other part,
	 * including the cancellation reason, as in the original order.
	 */
	public static void assertCancelled(Order original, Instant now, Result<Order, OrderEvent> actual) {
		Order cancelled = actual.value();
		assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);
		assertThat(cancelled.updatedAt().value()).isEqualTo(now);
		assertThat(cancelled.id()).isEqualTo(original.id());
		assertThat(cancelled.customerId()).isEqualTo(original.customerId());
		assertThat(cancelled.lines()).isEqualTo(original.lines());
		assertThat(cancelled.total()).isEqualTo(original.total());
		assertThat(cancelled.shippingAddress()).isEqualTo(original.shippingAddress());
		assertThat(cancelled.cancellationReason()).isEqualTo(original.cancellationReason());
		assertThat(cancelled.rejectionReason()).isEqualTo(original.rejectionReason());
		assertThat(cancelled.createdAt()).isEqualTo(original.createdAt());
		assertThat(cancelled.version()).isEqualTo(original.version());
	}

	/** The result is a change whose event records the cancellation and its reason. */
	public static void assertCancelledEvent(Result<Order, OrderEvent> actual) {
		Order order = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(OrderCancelled.class);
		OrderCancelled event = (OrderCancelled) actual.event().orElseThrow();
		assertThat(event.orderId()).isEqualTo(order.id());
		assertThat(event.cancellationReason()).isEqualTo(order.cancellationReason());
		assertThat(event.occurredAt()).isEqualTo(order.updatedAt().value());
	}

	public static void assertHasStatus(OrderStatus expected, Order actual) {
		assertThat(actual.status()).isEqualTo(expected);
	}

	/** The operation changed nothing: the result holds the same instance and no event. */
	public static void assertUnchanged(Order original, Result<Order, OrderEvent> actual) {
		assertThat(actual.value()).isSameAs(original);
		assertThat(actual.event()).isEmpty();
		assertThat(actual.changed()).isFalse();
	}

	public static void assertHasShippingAddress(Address expected, Order actual) {
		assertThat(actual.shippingAddress()).isEqualTo(expected);
	}

	public static void assertRejectedAsStatusNotAllowedToChangeShippingAddress(OrderStatus status,
			ThrowingCallable operation) {
		assertRejectedAsStatusNotAllowed(status, "shippingAddress cannot be changed in status " + status, operation);
	}

	public static void assertRejectedAsStatusNotAllowedToConfirm(OrderStatus status, ThrowingCallable operation) {
		assertRejectedAsStatusNotAllowed(status, "order cannot be confirmed in status " + status, operation);
	}

	public static void assertRejectedAsStatusNotAllowedToReject(OrderStatus status, ThrowingCallable operation) {
		assertRejectedAsStatusNotAllowed(status, "order cannot be rejected in status " + status, operation);
	}

	public static void assertRejectedAsStatusNotAllowedToRequestCancellation(OrderStatus status,
			ThrowingCallable operation) {
		assertRejectedAsStatusNotAllowed(status, "cancellation cannot be requested in status " + status, operation);
	}

	public static void assertRejectedAsStatusNotAllowedToCancel(OrderStatus status, ThrowingCallable operation) {
		assertRejectedAsStatusNotAllowed(status, "order cannot be cancelled in status " + status, operation);
	}

	private static void assertRejectedAsStatusNotAllowed(OrderStatus status, String expectedMessage,
			ThrowingCallable operation) {
		assertThatThrownBy(operation).isInstanceOfSatisfying(OrderStatusNotAllowedException.class, exception -> {
			assertThat(exception.code()).isEqualTo(OrderStatusNotAllowedException.CODE);
			assertThat(exception.status()).isEqualTo(status);
		}).hasMessage(expectedMessage);
	}

	/**
	 * Both orders have every part equal, including the version. Orders are equal by id, so
	 * {@link #assertSameOrder} does not compare their state; this does, for example, to check that an
	 * order is rebuilt from persistence as it was stored.
	 */
	public static void assertSameState(Order expected, Order actual) {
		assertThat(actual.id()).isEqualTo(expected.id());
		assertThat(actual.customerId()).isEqualTo(expected.customerId());
		assertThat(actual.status()).isEqualTo(expected.status());
		assertThat(actual.lines()).isEqualTo(expected.lines());
		assertThat(actual.total()).isEqualTo(expected.total());
		assertThat(actual.shippingAddress()).isEqualTo(expected.shippingAddress());
		assertThat(actual.cancellationReason()).isEqualTo(expected.cancellationReason());
		assertThat(actual.rejectionReason()).isEqualTo(expected.rejectionReason());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt());
		assertThat(actual.version()).isEqualTo(expected.version());
	}

	/** Both orders are equal, since they have the same identity. */
	public static void assertSameOrder(Order expected, Order actual) {
		assertThat(actual).isEqualTo(expected);
		assertThat(actual).hasSameHashCodeAs(expected);
	}

	public static void assertNotSameOrder(Order unexpected, Order actual) {
		assertThat(actual).isNotEqualTo(unexpected);
	}

	/**
	 * It is the original order, stored as rejected for the given reason: updated later and in its next version, and
	 * with every other part as it was.
	 */
	public static void assertStoredAsRejected(Order original, RejectionReason expectedReason, Order actual) {
		assertThat(actual.status()).isEqualTo(OrderStatus.REJECTED);
		assertThat(actual.rejectionReason()).isEqualTo(expectedReason);
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.customerId()).isEqualTo(original.customerId());
		assertThat(actual.lines()).isEqualTo(original.lines());
		assertThat(actual.total()).isEqualTo(original.total());
		assertThat(actual.shippingAddress()).isEqualTo(original.shippingAddress());
		assertThat(actual.cancellationReason()).isEqualTo(original.cancellationReason());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	/**
	 * It is the original order, stored as cancelled: updated later and in its next version, and with every other
	 * part as it was, including the reason of its cancellation.
	 */
	public static void assertStoredAsCancelled(Order original, Order actual) {
		assertThat(actual.status()).isEqualTo(OrderStatus.CANCELLED);
		assertThat(actual.cancellationReason()).isEqualTo(original.cancellationReason());
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.customerId()).isEqualTo(original.customerId());
		assertThat(actual.lines()).isEqualTo(original.lines());
		assertThat(actual.total()).isEqualTo(original.total());
		assertThat(actual.shippingAddress()).isEqualTo(original.shippingAddress());
		assertThat(actual.rejectionReason()).isEqualTo(original.rejectionReason());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	/**
	 * It is the original order, stored as confirmed: updated later and in its next version, and with every other
	 * part as it was.
	 */
	public static void assertStoredAsConfirmed(Order original, Order actual) {
		assertThat(actual.status()).isEqualTo(OrderStatus.CONFIRMED);
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.customerId()).isEqualTo(original.customerId());
		assertThat(actual.lines()).isEqualTo(original.lines());
		assertThat(actual.total()).isEqualTo(original.total());
		assertThat(actual.shippingAddress()).isEqualTo(original.shippingAddress());
		assertThat(actual.cancellationReason()).isEqualTo(original.cancellationReason());
		assertThat(actual.rejectionReason()).isEqualTo(original.rejectionReason());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	/** The order is stored with its cancellation requested, for the given reason. */
	public static void assertStoredWithCancellationRequested(CancellationReason expectedReason, Order actual) {
		assertThat(actual.status()).isEqualTo(OrderStatus.CANCELLATION_REQUESTED);
		assertThat(actual.cancellationReason()).isEqualTo(expectedReason);
	}

	/** The order is still in the expected status: without a cancellation or a rejection, and never changed. */
	public static void assertStillIn(OrderStatus expected, Order actual) {
		assertThat(actual.status()).isEqualTo(expected);
		assertThat(actual.cancellationReason()).isNull();
		assertThat(actual.rejectionReason()).isNull();
		assertThat(actual.version().value()).isZero();
	}

	public static void assertHasNoCancellationReason(Order actual) {
		assertThat(actual.cancellationReason()).isNull();
	}

	public static void assertHasNoRejectionReason(Order actual) {
		assertThat(actual.rejectionReason()).isNull();
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

	public static void assertRejectedAsTotalMismatch(Total expected, Total actual, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(OrderTotalMismatchException.class, OrderTotalMismatchException.CODE, "total",
				"total must be the total of the lines, " + expected + ", but was " + actual, creation);
	}

	public static void assertRejectedAsUpdatedBeforeCreated(UpdatedAt updatedAt, CreatedAt createdAt,
			ThrowingCallable creation) {
		UpdatedAtAssertions.assertRejectedAsBeforeCreation(updatedAt, createdAt, creation);
	}

}
