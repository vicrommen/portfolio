package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.Total;
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.status.RejectionReason;
import com.vromero.portfolio.order_service.order.domain.timestamp.CreatedAt;
import com.vromero.portfolio.order_service.order.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

/**
 * Creates {@link Order} instances for tests, rebuilt through the canonical constructor from the
 * mothers of its parts. Each {@code withX} method returns the given order with a single part
 * changed, for scenarios about that part.
 */
public final class OrderMother {

	private OrderMother() {
	}

	/** A stored pending order with two lines, created and updated at the same moment. */
	public static Order random() {
		OrderLines lines = OrderLinesMother.random();
		CreatedAt createdAt = CreatedAtMother.at(InstantMother.past());
		return new Order(OrderIdMother.random(), CustomerIdMother.random(), OrderStatus.PENDING, lines,
				lines.total(), AddressMother.random(), null, null, createdAt, UpdatedAtMother.at(InstantMother.past()),
				VersionMother.stored());
	}

	/** A random confirmed order: the only ones whose cancellation can be requested. */
	public static Order confirmed() {
		return withStatus(random(), OrderStatus.CONFIRMED);
	}

	/**
	 * A random order with the given values of the fields that searches filter and sort by, and of the id
	 * that breaks their ties.
	 */
	public static Order withSearchFields(OrderId id, CustomerId customerId, OrderStatus status,
			CreatedAt createdAt) {
		return withCreatedAt(withStatus(withCustomerId(withId(random(), id), customerId), status), createdAt);
	}

	public static Order withId(Order order, OrderId id) {
		return new Order(id, order.customerId(), order.status(), order.lines(), order.total(),
				order.shippingAddress(), order.cancellationReason(), order.rejectionReason(), order.createdAt(),
				order.updatedAt(), order.version());
	}

	public static Order withCustomerId(Order order, CustomerId customerId) {
		return new Order(order.id(), customerId, order.status(), order.lines(), order.total(),
				order.shippingAddress(), order.cancellationReason(), order.rejectionReason(), order.createdAt(),
				order.updatedAt(), order.version());
	}

	/**
	 * The given order in another status. A status of cancellation requires a cancellation reason, and
	 * the rejected status a rejection reason: if the order has none, a random one is added.
	 */
	public static Order withStatus(Order order, OrderStatus status) {
		CancellationReason cancellationReason = order.cancellationReason();
		if (cancellationReason == null && isCancellation(status)) {
			cancellationReason = CancellationReasonMother.random();
		}
		RejectionReason rejectionReason = order.rejectionReason();
		if (rejectionReason == null && status == OrderStatus.REJECTED) {
			rejectionReason = RejectionReasonMother.random();
		}
		return new Order(order.id(), order.customerId(), status, order.lines(), order.total(),
				order.shippingAddress(), cancellationReason, rejectionReason, order.createdAt(), order.updatedAt(), order.version());
	}

	/** The given order in another status and with another cancellation reason, which may be missing. */
	public static Order withStatusAndCancellationReason(Order order, OrderStatus status,
			CancellationReason cancellationReason) {
		return new Order(order.id(), order.customerId(), status, order.lines(), order.total(),
				order.shippingAddress(), cancellationReason, order.rejectionReason(), order.createdAt(),
				order.updatedAt(), order.version());
	}

	/** The given order in another status and with another rejection reason, which may be missing. */
	public static Order withStatusAndRejectionReason(Order order, OrderStatus status,
			RejectionReason rejectionReason) {
		return new Order(order.id(), order.customerId(), status, order.lines(), order.total(),
				order.shippingAddress(), order.cancellationReason(), rejectionReason, order.createdAt(),
				order.updatedAt(), order.version());
	}

	private static boolean isCancellation(OrderStatus status) {
		return status == OrderStatus.CANCELLATION_REQUESTED || status == OrderStatus.CANCELLED;
	}

	/** The given order with other lines and the given total, which may not match them. */
	public static Order withLines(Order order, OrderLines lines, Total total) {
		return new Order(order.id(), order.customerId(), order.status(), lines, total, order.shippingAddress(),
				order.cancellationReason(), order.rejectionReason(), order.createdAt(), order.updatedAt(), order.version());
	}

	public static Order withTotal(Order order, Total total) {
		return new Order(order.id(), order.customerId(), order.status(), order.lines(), total,
				order.shippingAddress(), order.cancellationReason(), order.rejectionReason(), order.createdAt(),
				order.updatedAt(), order.version());
	}

	public static Order withShippingAddress(Order order, Address shippingAddress) {
		return new Order(order.id(), order.customerId(), order.status(), order.lines(), order.total(),
				shippingAddress, order.cancellationReason(), order.rejectionReason(), order.createdAt(),
				order.updatedAt(), order.version());
	}

	public static Order withCancellationReason(Order order, CancellationReason cancellationReason) {
		return new Order(order.id(), order.customerId(), order.status(), order.lines(), order.total(),
				order.shippingAddress(), cancellationReason, order.rejectionReason(), order.createdAt(),
				order.updatedAt(), order.version());
	}

	public static Order withRejectionReason(Order order, RejectionReason rejectionReason) {
		return new Order(order.id(), order.customerId(), order.status(), order.lines(), order.total(),
				order.shippingAddress(), order.cancellationReason(), rejectionReason, order.createdAt(),
				order.updatedAt(), order.version());
	}

	public static Order withCreatedAt(Order order, CreatedAt createdAt) {
		return new Order(order.id(), order.customerId(), order.status(), order.lines(), order.total(),
				order.shippingAddress(), order.cancellationReason(), order.rejectionReason(), createdAt,
				order.updatedAt(), order.version());
	}

	public static Order withVersion(Order order, Version version) {
		return new Order(order.id(), order.customerId(), order.status(), order.lines(), order.total(),
				order.shippingAddress(), order.cancellationReason(), order.rejectionReason(), order.createdAt(),
				order.updatedAt(), version);
	}

	public static Order withUpdatedAt(Order order, UpdatedAt updatedAt) {
		return new Order(order.id(), order.customerId(), order.status(), order.lines(), order.total(),
				order.shippingAddress(), order.cancellationReason(), order.rejectionReason(), order.createdAt(),
				updatedAt, order.version());
	}

}
