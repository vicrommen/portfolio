package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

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
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Aggregate;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * Order placed by a customer: the root of the order aggregate.
 * <p>
 * Immutable: every change returns a new instance. New orders are placed with {@link #place}; the
 * canonical constructor only rebuilds an existing order (for example, from persistence). Both
 * validate it, so an invalid order cannot exist.
 * <p>
 * Invariants:
 * <ul>
 * <li>Every part is mandatory except the reasons and the version ({@code null} when absent): the
 * cancellation reason is mandatory once the cancellation has been requested, and the rejection
 * reason once the order has been rejected.</li>
 * <li>The total is always the total of the lines. It is stored so that orders can be filtered by
 * it, and checked against the lines.</li>
 * <li>The last update is not before the creation, as validated by {@link UpdatedAt}.</li>
 * <li>The version is {@code null} until the order is stored. The order carries it without comparing
 * or incrementing it: new orders have none, operations requested by a client on the order it read
 * ({@link #changeShippingAddress} and {@link #requestCancellation}) set the version the client read,
 * any other operation keeps it, and the persistence adapters set the stored one when they store or
 * rebuild the order (ADR-0036).</li>
 * </ul>
 * Orders are equal by identity: two instances with the same id are the same order, whatever their
 * state.
 */
@RecordBuilder
public record Order(OrderId id, CustomerId customerId, OrderStatus status, OrderLines lines, Total total,
		Address shippingAddress, CancellationReason cancellationReason, RejectionReason rejectionReason,
		CreatedAt createdAt, UpdatedAt updatedAt, Version version)
		implements Aggregate<OrderId>, OrderBuilder.With {

	private static final String ID = "id";
	private static final String CUSTOMER_ID = "customerId";
	private static final String STATUS = "status";
	private static final String LINES = "lines";
	private static final String TOTAL = "total";
	private static final String SHIPPING_ADDRESS = "shippingAddress";
	private static final String CREATED_AT = "createdAt";
	private static final String UPDATED_AT = "updatedAt";
	private static final String CANCELLATION_REASON = "cancellationReason";
	private static final String REJECTION_REASON = "rejectionReason";
	private static final String VERSION = "version";

	/** Statuses in which the order has not been shipped yet, so its shipping address can change. */
	private static final Set<OrderStatus> SHIPPING_ADDRESS_CHANGEABLE = EnumSet.of(OrderStatus.PENDING,
			OrderStatus.CONFIRMED);

	/** Statuses in which the order is still active, so its cancellation can be requested. */
	private static final Set<OrderStatus> CANCELLATION_REQUESTABLE = EnumSet.of(OrderStatus.PENDING,
			OrderStatus.CONFIRMED);

	/** Statuses of an order whose cancellation was requested, which always have a cancellation reason. */
	private static final Set<OrderStatus> CANCELLATION = EnumSet.of(OrderStatus.CANCELLATION_REQUESTED,
			OrderStatus.CANCELLED);

	public Order {
		requireNonNull(ValueUtils.of(ID, id));
		requireNonNull(ValueUtils.of(CUSTOMER_ID, customerId));
		requireNonNull(ValueUtils.of(STATUS, status));
		requireNonNull(ValueUtils.of(LINES, lines));
		requireNonNull(ValueUtils.of(TOTAL, total));
		requireNonNull(ValueUtils.of(SHIPPING_ADDRESS, shippingAddress));
		requireNonNull(ValueUtils.of(CREATED_AT, createdAt));
		requireNonNull(ValueUtils.of(UPDATED_AT, updatedAt));
		if (CANCELLATION.contains(status)) {
			requireNonNull(ValueUtils.of(CANCELLATION_REASON, cancellationReason));
		}
		if (status == OrderStatus.REJECTED) {
			requireNonNull(ValueUtils.of(REJECTION_REASON, rejectionReason));
		}
		requireTotalOfLines(total, lines);
		updatedAt.validateNotBefore(createdAt);
	}

	/**
	 * Places a new order: pending, without a version, with a newly generated id, the total of its
	 * lines and no reasons. It is created and updated at the current moment of the clock, read once so
	 * that both moments are the same. Emits {@link OrderPlaced}.
	 * <p>
	 * Unlike the other operations, it is not idempotent: every call generates a new order.
	 */
	public static Result<Order, OrderEvent> place(CustomerId customerId, OrderLines lines, Address shippingAddress,
			Clock clock) {
		requireNonNull(ValueUtils.of(LINES, lines));
		Objects.requireNonNull(clock, "clock must not be null");
		CreatedAt createdAt = CreatedAt.now(clock);
		UpdatedAt updatedAt = UpdatedAt.of(createdAt.value(), clock);
		Order order = new Order(OrderId.generate(), customerId, OrderStatus.PENDING, lines, lines.total(),
				shippingAddress, null, null, createdAt, updatedAt, null);
		return Result.changed(order, OrderPlaced.of(order));
	}

	/**
	 * Changes the shipping address and updates the order at the current moment of the clock. Emits
	 * {@link ShippingAddressChanged}.
	 * <p>
	 * The address is changed by a client on the order it read: the changed order carries the version
	 * the client read ({@code expectedVersion}), not the one it was loaded with, so that persistence
	 * stores it only if nobody changed it since the client read it (ADR-0036).
	 * <p>
	 * Idempotent: if the order already has that address, it is returned unchanged, with its current
	 * version and without an event, whatever its status. So a request that is processed again after
	 * the order moved to another status, or was changed again, does not fail.
	 *
	 * @throws OrderStatusNotAllowedException if the address differs and the order is neither pending
	 * nor confirmed
	 */
	public Result<Order, OrderEvent> changeShippingAddress(Version expectedVersion, Address newShippingAddress,
			Clock clock) {
		requireNonNull(ValueUtils.of(VERSION, expectedVersion));
		requireNonNull(ValueUtils.of(SHIPPING_ADDRESS, newShippingAddress));
		Objects.requireNonNull(clock, "clock must not be null");
		if (shippingAddress.equals(newShippingAddress)) {
			return Result.unchanged(this);
		}
		if (!SHIPPING_ADDRESS_CHANGEABLE.contains(status)) {
			throw OrderStatusNotAllowedException.toChangeShippingAddress(status);
		}
		Order changed = with(order -> order.version(expectedVersion)
				.shippingAddress(newShippingAddress)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(changed, ShippingAddressChanged.of(changed));
	}

	/**
	 * Confirms the order, once the steps that process it have accepted it, and updates it at the
	 * current moment of the clock. Emits {@link OrderConfirmed}.
	 * <p>
	 * Idempotent: if the order is already confirmed, it is returned unchanged, without an event.
	 *
	 * @throws OrderStatusNotAllowedException if the order is not pending: it was rejected, or its
	 * cancellation was requested. The exception carries the status, so the caller can tell these
	 * cases apart.
	 */
	public Result<Order, OrderEvent> confirm(Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		if (status == OrderStatus.CONFIRMED) {
			return Result.unchanged(this);
		}
		if (status != OrderStatus.PENDING) {
			throw OrderStatusNotAllowedException.toConfirm(status);
		}
		Order confirmed = with(order -> order.status(OrderStatus.CONFIRMED).updatedAt(UpdatedAt.now(clock)));
		return Result.changed(confirmed, OrderConfirmed.of(confirmed));
	}

	/**
	 * Rejects the order with the given reason, once the steps that process it have not accepted it,
	 * and updates it at the current moment of the clock. Emits {@link OrderRejected}.
	 * <p>
	 * Idempotent: if the order is already rejected with the same reason, it is returned unchanged,
	 * without an event.
	 *
	 * @throws OrderStatusNotAllowedException if the order is not pending: it was confirmed, its
	 * cancellation was requested, or it was already rejected with another reason. The exception
	 * carries the status, so the caller can tell these cases apart.
	 */
	public Result<Order, OrderEvent> reject(RejectionReason reason, Clock clock) {
		requireNonNull(ValueUtils.of(REJECTION_REASON, reason));
		Objects.requireNonNull(clock, "clock must not be null");
		if (status == OrderStatus.REJECTED && reason.equals(rejectionReason)) {
			return Result.unchanged(this);
		}
		if (status != OrderStatus.PENDING) {
			throw OrderStatusNotAllowedException.toReject(status);
		}
		Order rejected = with(order -> order.status(OrderStatus.REJECTED)
				.rejectionReason(reason)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(rejected, OrderRejected.of(rejected));
	}

	/**
	 * Requests the cancellation of the order with the given reason and updates it at the current
	 * moment of the clock. The order waits for the steps that process it to undo what was done for it
	 * before it is cancelled. Emits {@link OrderCancellationRequested}.
	 * <p>
	 * The cancellation is requested by a client on the order it read: the changed order carries the
	 * version the client read ({@code expectedVersion}), not the one it was loaded with, so that
	 * persistence stores it only if nobody changed it since the client read it (ADR-0036).
	 * <p>
	 * Idempotent: if the cancellation was already requested with the same reason, whether it is still
	 * requested or already completed, the order is returned unchanged, with its current version and
	 * without an event. So a request that is processed again does not fail, even if it is based on an
	 * older version.
	 *
	 * @throws OrderStatusNotAllowedException if the order is neither pending nor confirmed, or its
	 * cancellation was already requested with another reason
	 */
	public Result<Order, OrderEvent> requestCancellation(Version expectedVersion, CancellationReason reason,
			Clock clock) {
		requireNonNull(ValueUtils.of(VERSION, expectedVersion));
		requireNonNull(ValueUtils.of(CANCELLATION_REASON, reason));
		Objects.requireNonNull(clock, "clock must not be null");
		if (CANCELLATION.contains(status) && reason.equals(cancellationReason)) {
			return Result.unchanged(this);
		}
		if (!CANCELLATION_REQUESTABLE.contains(status)) {
			throw OrderStatusNotAllowedException.toRequestCancellation(status);
		}
		Order requested = with(order -> order.version(expectedVersion)
				.status(OrderStatus.CANCELLATION_REQUESTED)
				.cancellationReason(reason)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(requested, OrderCancellationRequested.of(requested));
	}

	/**
	 * Cancels the order, once the steps that process it have undone what was done for it, and updates
	 * it at the current moment of the clock. It keeps the reason given when the cancellation was
	 * requested. Emits {@link OrderCancelled}.
	 * <p>
	 * Idempotent: if the order is already cancelled, it is returned unchanged, without an event.
	 *
	 * @throws OrderStatusNotAllowedException if the cancellation of the order has not been requested
	 */
	public Result<Order, OrderEvent> cancel(Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		if (status == OrderStatus.CANCELLED) {
			return Result.unchanged(this);
		}
		if (status != OrderStatus.CANCELLATION_REQUESTED) {
			throw OrderStatusNotAllowedException.toCancel(status);
		}
		Order cancelled = with(order -> order.status(OrderStatus.CANCELLED).updatedAt(UpdatedAt.now(clock)));
		return Result.changed(cancelled, OrderCancelled.of(cancelled));
	}

	private static void requireTotalOfLines(Total total, OrderLines lines) {
		Total expected = lines.total();
		if (!total.equals(expected)) {
			throw new OrderTotalMismatchException(expected, total);
		}
	}

	@Override
	public boolean equals(Object other) {
		return this == other || (other instanceof Order order && id.equals(order.id));
	}

	@Override
	public int hashCode() {
		return id.hashCode();
	}

}
