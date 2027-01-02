package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertCancellationRequested;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertCancelled;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertCancelledEvent;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertCancellationRequestedEvent;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertConfirmed;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertConfirmedEvent;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertHasNoCancellationReason;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertHasNoRejectionReason;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertHasShippingAddress;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertHasStatus;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertNotSameOrder;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertOrderRejected;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertOrderRejectedEvent;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertPlaced;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertPlacedEvent;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsStatusNotAllowedToCancel;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsStatusNotAllowedToChangeShippingAddress;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsStatusNotAllowedToConfirm;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsStatusNotAllowedToReject;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsStatusNotAllowedToRequestCancellation;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsTotalMismatch;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsUpdatedBeforeCreated;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertSameOrder;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertShippingAddressChanged;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertShippingAddressChangedEvent;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertUnchanged;

import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.Total;
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.status.RejectionReason;
import com.vromero.portfolio.order_service.order.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CancellationReasonMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CustomerIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.order_service.utils.mothers.order.RejectionReasonMother;
import com.vromero.portfolio.order_service.utils.mothers.order.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class OrderTest {

	private final Clock clock = InstantMother.fixedClock();

	@Test
	void placeCreatesAPendingOrder() {
		// Given a customer, the lines and the shipping address
		CustomerId customerId = CustomerIdMother.random();
		OrderLines lines = OrderLinesMother.random();
		Address shippingAddress = AddressMother.random();

		// When the order is placed
		Order order = Order.place(customerId, lines, shippingAddress, clock).value();

		// Then it is pending, with those parts and their total, created and updated now
		assertPlaced(customerId, lines, shippingAddress, InstantMother.now(), order);
	}

	@Test
	void placeEmitsOrderPlacedWithTheOrderData() {
		// When an order is placed
		Result<Order, OrderEvent> result = Order.place(CustomerIdMother.random(), OrderLinesMother.random(),
				AddressMother.random(), clock);

		// Then the change is recorded by an OrderPlaced event with the data of the order
		assertPlacedEvent(result);
	}

	@Test
	void placeGeneratesADifferentIdEachTime() {
		// When two orders are placed with the same data
		Order first = Order.place(CustomerIdMother.random(), OrderLinesMother.random(), AddressMother.random(), clock)
				.value();
		Order second = Order.place(first.customerId(), first.lines(), first.shippingAddress(), clock).value();

		// Then they are different orders
		assertNotSameOrder(first, second);
	}

	@Test
	void placeRejectsMissingCustomerId() {
		// When an order is placed without customer id
		// Then it is rejected
		assertRejectedAsMissing("customerId",
				() -> Order.place(null, OrderLinesMother.random(), AddressMother.random(), clock));
	}

	@Test
	void placeRejectsMissingLines() {
		// When an order is placed without lines
		// Then it is rejected
		assertRejectedAsMissing("lines",
				() -> Order.place(CustomerIdMother.random(), null, AddressMother.random(), clock));
	}

	@Test
	void placeRejectsMissingShippingAddress() {
		// When an order is placed without shipping address
		// Then it is rejected
		assertRejectedAsMissing("shippingAddress",
				() -> Order.place(CustomerIdMother.random(), OrderLinesMother.random(), null, clock));
	}

	@Test
	void acceptsOrderWithoutCancellationReason() {
		// When an order is rebuilt without cancellation reason
		Order order = OrderMother.random();

		// Then it has none
		assertHasNoCancellationReason(order);
	}

	@Test
	void acceptsOrderWithCancellationReason() {
		// When an order is rebuilt with a cancellation reason
		// Then it is accepted
		OrderMother.withCancellationReason(OrderMother.random(), CancellationReasonMother.random());
	}

	@ParameterizedTest
	@EnumSource(names = { "CANCELLATION_REQUESTED", "CANCELLED" })
	void rejectsCancellationWithoutReason(OrderStatus status) {
		// When an order whose cancellation was requested is rebuilt without cancellation reason
		// Then it is rejected
		assertRejectedAsMissing("cancellationReason",
				() -> OrderMother.withStatusAndCancellationReason(OrderMother.random(), status, null));
	}

	@Test
	void acceptsOrderWithoutRejectionReason() {
		// When an order is rebuilt without rejection reason
		Order order = OrderMother.random();

		// Then it has none
		assertHasNoRejectionReason(order);
	}

	@Test
	void acceptsOrderWithRejectionReason() {
		// When an order is rebuilt with a rejection reason
		// Then it is accepted
		OrderMother.withRejectionReason(OrderMother.random(), RejectionReasonMother.random());
	}

	@Test
	void rejectsRejectedOrderWithoutReason() {
		// When a rejected order is rebuilt without rejection reason
		// Then it is rejected
		assertRejectedAsMissing("rejectionReason",
				() -> OrderMother.withStatusAndRejectionReason(OrderMother.random(), OrderStatus.REJECTED, null));
	}

	@Test
	void isTheSameOrderWhenIdsAreEqualWhateverItsState() {
		// Given an order
		Order order = OrderMother.random();

		// When another one has the same id but a different status
		Order otherState = OrderMother.withStatus(order, OrderStatus.CONFIRMED);

		// Then both are the same order
		assertSameOrder(order, otherState);
	}

	@Test
	void isAnotherOrderWhenIdsDiffer() {
		// Given an order
		Order order = OrderMother.random();

		// When another one only differs in its id
		Order otherId = OrderMother.withId(order, OrderIdMother.random());

		// Then they are different orders
		assertNotSameOrder(order, otherId);
	}

	@Test
	void rejectsTotalThatIsNotTheTotalOfTheLines() {
		// Given an order and a total that does not match its lines
		Order order = OrderMother.random();
		Total otherTotal = Total.of(PriceMother.inEuros("1.00"), QuantityMother.of(1));

		// When the order is rebuilt with that total
		// Then it is rejected
		assertRejectedAsTotalMismatch(order.lines().total(), otherTotal,
				() -> OrderMother.withTotal(order, otherTotal));
	}

	@Test
	void acceptsTotalOfOtherLines() {
		// Given other lines
		OrderLines lines = OrderLinesMother.random();

		// When an order is rebuilt with them and their total
		// Then it is accepted
		OrderMother.withLines(OrderMother.random(), lines, lines.total());
	}

	@Test
	void rejectsUpdateBeforeCreation() {
		// Given an order and a moment before its creation
		Order order = OrderMother.random();
		UpdatedAt before = UpdatedAtMother.at(order.createdAt().value().minusSeconds(1));

		// When the order is rebuilt as updated at that moment
		// Then it is rejected
		assertRejectedAsUpdatedBeforeCreated(before, order.createdAt(),
				() -> OrderMother.withUpdatedAt(order, before));
	}

	@Test
	void rejectsMissingId() {
		// When an order is rebuilt without id
		// Then it is rejected
		assertRejectedAsMissing("id", () -> OrderMother.withId(OrderMother.random(), null));
	}

	@Test
	void rejectsMissingCustomerId() {
		// When an order is rebuilt without customer id
		// Then it is rejected
		assertRejectedAsMissing("customerId", () -> OrderMother.withCustomerId(OrderMother.random(), null));
	}

	@Test
	void rejectsMissingStatus() {
		// When an order is rebuilt without status
		// Then it is rejected
		assertRejectedAsMissing("status", () -> OrderMother.withStatus(OrderMother.random(), null));
	}

	@Test
	void rejectsMissingLines() {
		// When an order is rebuilt without lines
		// Then it is rejected
		Order order = OrderMother.random();
		assertRejectedAsMissing("lines", () -> OrderMother.withLines(order, null, order.total()));
	}

	@Test
	void rejectsMissingTotal() {
		// When an order is rebuilt without total
		// Then it is rejected
		assertRejectedAsMissing("total", () -> OrderMother.withTotal(OrderMother.random(), null));
	}

	@Test
	void rejectsMissingShippingAddress() {
		// When an order is rebuilt without shipping address
		// Then it is rejected
		assertRejectedAsMissing("shippingAddress", () -> OrderMother.withShippingAddress(OrderMother.random(), null));
	}

	@Test
	void rejectsMissingCreatedAt() {
		// When an order is rebuilt without creation moment
		// Then it is rejected
		assertRejectedAsMissing("createdAt", () -> OrderMother.withCreatedAt(OrderMother.random(), null));
	}

	@Test
	void rejectsMissingUpdatedAt() {
		// When an order is rebuilt without update moment
		// Then it is rejected
		assertRejectedAsMissing("updatedAt", () -> OrderMother.withUpdatedAt(OrderMother.random(), null));
	}


	@ParameterizedTest
	@EnumSource(names = { "PENDING", "CONFIRMED" })
	void changeShippingAddressChangesItBeforeShipping(OrderStatus status) {
		// Given an order that has not been shipped yet and another address
		Order order = OrderMother.withStatus(OrderMother.random(), status);
		Address newAddress = AddressMother.inFrance();

		// When its shipping address is changed on its current version
		Result<Order, OrderEvent> result = order.changeShippingAddress(order.version(), newAddress, clock);

		// Then the order has the new address, is updated now and keeps everything else
		assertShippingAddressChanged(order, order.version(), newAddress, InstantMother.now(), result);
	}

	@Test
	void changeShippingAddressIsBasedOnTheVersionTheClientRead() {
		// Given an order that was changed after a client read it
		Order order = OrderMother.random();
		Version outdated = VersionMother.outdated();
		Address newAddress = AddressMother.inFrance();

		// When the client changes its shipping address on the version it read
		Result<Order, OrderEvent> result = order.changeShippingAddress(outdated, newAddress, clock);

		// Then the order carries the version the client read, for persistence to reject it
		assertShippingAddressChanged(order, outdated, newAddress, InstantMother.now(), result);
	}

	@Test
	void changeShippingAddressEmitsShippingAddressChanged() {
		// Given an order and another address
		Order order = OrderMother.random();

		// When its shipping address is changed
		Result<Order, OrderEvent> result = order.changeShippingAddress(order.version(), AddressMother.inFrance(), clock);

		// Then the change is recorded by a ShippingAddressChanged event with the new address
		assertShippingAddressChangedEvent(result);
	}

	@Test
	void changeShippingAddressDoesNotModifyTheOriginalOrder() {
		// Given an order
		Order order = OrderMother.random();
		Address originalAddress = order.shippingAddress();

		// When its shipping address is changed
		order.changeShippingAddress(order.version(), AddressMother.inFrance(), clock);

		// Then the original order keeps its address
		assertHasShippingAddress(originalAddress, order);
	}

	@ParameterizedTest
	@EnumSource(OrderStatus.class)
	void changeShippingAddressToTheSameAddressChangesNothingWhateverTheStatus(OrderStatus status) {
		// Given an order in any status
		Order order = OrderMother.withStatus(OrderMother.random(), status);

		// When its shipping address is changed to the one it already has
		Result<Order, OrderEvent> result = order.changeShippingAddress(order.version(), order.shippingAddress(),
				clock);

		// Then the same order is returned, without an event
		assertUnchanged(order, result);
	}

	@Test
	void changeShippingAddressToTheSameAddressKeepsTheCurrentVersion() {
		// Given an order
		Order order = OrderMother.random();

		// When its shipping address is changed to the one it already has, on an older version
		Result<Order, OrderEvent> result = order.changeShippingAddress(VersionMother.outdated(),
				order.shippingAddress(), clock);

		// Then the same order is returned, with its current version and without an event
		assertUnchanged(order, result);
	}

	@ParameterizedTest
	@EnumSource(names = { "REJECTED", "CANCELLATION_REQUESTED", "CANCELLED" })
	void changeShippingAddressRejectsOrdersThatWillNotBeShipped(OrderStatus status) {
		// Given an order that will not be shipped
		Order order = OrderMother.withStatus(OrderMother.random(), status);

		// When its shipping address is changed to another one
		// Then it is rejected because of its status
		assertRejectedAsStatusNotAllowedToChangeShippingAddress(status,
				() -> order.changeShippingAddress(order.version(), AddressMother.inFrance(), clock));
	}

	@Test
	void changeShippingAddressRejectsMissingAddress() {
		// Given an order
		Order order = OrderMother.random();

		// When its shipping address is changed to none
		// Then it is rejected
		assertRejectedAsMissing("shippingAddress",
				() -> order.changeShippingAddress(order.version(), null, clock));
	}

	@Test
	void changeShippingAddressRejectsMissingVersion() {
		// Given an order
		Order order = OrderMother.random();

		// When its shipping address is changed without the version the client read
		// Then it is rejected
		assertRejectedAsMissing("version",
				() -> order.changeShippingAddress(null, AddressMother.inFrance(), clock));
	}

	@Test
	void confirmConfirmsAPendingOrder() {
		// Given a pending order
		Order order = OrderMother.random();

		// When it is confirmed
		Result<Order, OrderEvent> result = order.confirm(clock);

		// Then it is confirmed, it is updated now and keeps everything else
		assertConfirmed(order, InstantMother.now(), result);
	}

	@Test
	void confirmEmitsOrderConfirmed() {
		// Given a pending order
		Order order = OrderMother.random();

		// When it is confirmed
		Result<Order, OrderEvent> result = order.confirm(clock);

		// Then the change is recorded by an OrderConfirmed event
		assertConfirmedEvent(result);
	}

	@Test
	void confirmDoesNotModifyTheOriginalOrder() {
		// Given a pending order
		Order order = OrderMother.random();

		// When it is confirmed
		order.confirm(clock);

		// Then the original order is still pending
		assertHasStatus(OrderStatus.PENDING, order);
	}

	@Test
	void confirmChangesNothingIfTheOrderIsAlreadyConfirmed() {
		// Given a confirmed order
		Order order = OrderMother.withStatus(OrderMother.random(), OrderStatus.CONFIRMED);

		// When it is confirmed again
		Result<Order, OrderEvent> result = order.confirm(clock);

		// Then the same order is returned, without an event
		assertUnchanged(order, result);
	}

	@ParameterizedTest
	@EnumSource(names = { "REJECTED", "CANCELLATION_REQUESTED", "CANCELLED" })
	void confirmRejectsOrdersThatAreNoLongerPending(OrderStatus status) {
		// Given an order that was rejected or whose cancellation was requested
		Order order = OrderMother.withStatus(OrderMother.random(), status);

		// When it is confirmed
		// Then it is rejected because of its status
		assertRejectedAsStatusNotAllowedToConfirm(status, () -> order.confirm(clock));
	}

	@Test
	void rejectRejectsAPendingOrder() {
		// Given a pending order and a reason
		Order order = OrderMother.random();
		RejectionReason reason = RejectionReasonMother.random();

		// When it is rejected
		Result<Order, OrderEvent> result = order.reject(reason, clock);

		// Then it is rejected with that reason, it is updated now and keeps everything else
		assertOrderRejected(order, reason, InstantMother.now(), result);
	}

	@Test
	void rejectEmitsOrderRejected() {
		// Given a pending order
		Order order = OrderMother.random();

		// When it is rejected
		Result<Order, OrderEvent> result = order.reject(RejectionReasonMother.random(), clock);

		// Then the change is recorded by an OrderRejected event with the reason
		assertOrderRejectedEvent(result);
	}

	@Test
	void rejectDoesNotModifyTheOriginalOrder() {
		// Given a pending order
		Order order = OrderMother.random();

		// When it is rejected
		order.reject(RejectionReasonMother.random(), clock);

		// Then the original order is still pending
		assertHasStatus(OrderStatus.PENDING, order);
	}

	@Test
	void rejectWithTheSameReasonChangesNothing() {
		// Given an order already rejected
		Order order = OrderMother.withStatusAndRejectionReason(OrderMother.random(), OrderStatus.REJECTED,
				RejectionReasonMother.random());

		// When it is rejected again with the same reason
		Result<Order, OrderEvent> result = order.reject(RejectionReasonMother.random(), clock);

		// Then the same order is returned, without an event
		assertUnchanged(order, result);
	}

	@Test
	void rejectWithAnotherReasonIsRejected() {
		// Given an order already rejected
		Order order = OrderMother.withStatusAndRejectionReason(OrderMother.random(), OrderStatus.REJECTED,
				RejectionReasonMother.random());

		// When it is rejected again with another reason
		// Then it is rejected because of its status
		assertRejectedAsStatusNotAllowedToReject(OrderStatus.REJECTED,
				() -> order.reject(RejectionReasonMother.other(), clock));
	}

	@ParameterizedTest
	@EnumSource(names = { "CONFIRMED", "CANCELLATION_REQUESTED", "CANCELLED" })
	void rejectRejectsOrdersThatAreNoLongerPending(OrderStatus status) {
		// Given an order that was confirmed or whose cancellation was requested
		Order order = OrderMother.withStatus(OrderMother.random(), status);

		// When it is rejected
		// Then it is rejected because of its status
		assertRejectedAsStatusNotAllowedToReject(status, () -> order.reject(RejectionReasonMother.random(), clock));
	}

	@Test
	void rejectRejectsMissingReason() {
		// Given a pending order
		Order order = OrderMother.random();

		// When it is rejected without reason
		// Then it is rejected
		assertRejectedAsMissing("rejectionReason", () -> order.reject(null, clock));
	}

	@Test
	void requestCancellationLeavesTheOrderWaitingToBeCancelled() {
		// Given a confirmed order and a reason
		Order order = OrderMother.confirmed();
		CancellationReason reason = CancellationReasonMother.random();

		// When its cancellation is requested on its current version
		Result<Order, OrderEvent> result = order.requestCancellation(order.version(), reason, clock);

		// Then its cancellation is requested with that reason, it is updated now and keeps everything else
		assertCancellationRequested(order, order.version(), reason, InstantMother.now(), result);
	}

	@Test
	void requestCancellationIsBasedOnTheVersionTheClientRead() {
		// Given a confirmed order that was changed after a client read it
		Order order = OrderMother.confirmed();
		Version outdated = VersionMother.outdated();
		CancellationReason reason = CancellationReasonMother.random();

		// When the client requests its cancellation on the version it read
		Result<Order, OrderEvent> result = order.requestCancellation(outdated, reason, clock);

		// Then the order carries the version the client read, for persistence to reject it
		assertCancellationRequested(order, outdated, reason, InstantMother.now(), result);
	}

	@Test
	void requestCancellationEmitsOrderCancellationRequested() {
		// Given a confirmed order
		Order order = OrderMother.confirmed();

		// When its cancellation is requested
		Result<Order, OrderEvent> result = order.requestCancellation(order.version(), CancellationReasonMother.random(), clock);

		// Then the change is recorded by an OrderCancellationRequested event with the reason
		assertCancellationRequestedEvent(result);
	}

	@Test
	void requestCancellationDoesNotModifyTheOriginalOrder() {
		// Given a confirmed order
		Order order = OrderMother.confirmed();

		// When its cancellation is requested
		order.requestCancellation(order.version(), CancellationReasonMother.random(), clock);

		// Then the original order is still confirmed
		assertHasStatus(OrderStatus.CONFIRMED, order);
	}

	@ParameterizedTest
	@EnumSource(names = { "CANCELLATION_REQUESTED", "CANCELLED" })
	void requestCancellationWithTheSameReasonChangesNothing(OrderStatus status) {
		// Given an order whose cancellation was already requested, and maybe completed
		Order order = OrderMother.withStatusAndCancellationReason(OrderMother.random(), status,
				CancellationReasonMother.random());

		// When its cancellation is requested again with the same reason
		Result<Order, OrderEvent> result = order.requestCancellation(order.version(), CancellationReasonMother.random(), clock);

		// Then the same order is returned, without an event
		assertUnchanged(order, result);
	}

	@Test
	void requestCancellationWithTheSameReasonKeepsTheCurrentVersion() {
		// Given an order whose cancellation was already requested
		Order order = OrderMother.withStatusAndCancellationReason(OrderMother.random(),
				OrderStatus.CANCELLATION_REQUESTED, CancellationReasonMother.random());

		// When it is requested again with the same reason, on an older version
		Result<Order, OrderEvent> result = order.requestCancellation(VersionMother.outdated(),
				CancellationReasonMother.random(), clock);

		// Then the same order is returned, with its current version and without an event
		assertUnchanged(order, result);
	}

	@ParameterizedTest
	@EnumSource(names = { "CANCELLATION_REQUESTED", "CANCELLED" })
	void requestCancellationWithAnotherReasonIsRejected(OrderStatus status) {
		// Given an order whose cancellation was already requested, and maybe completed
		Order order = OrderMother.withStatusAndCancellationReason(OrderMother.random(), status,
				CancellationReasonMother.random());

		// When its cancellation is requested again with another reason
		// Then it is rejected because of its status
		assertRejectedAsStatusNotAllowedToRequestCancellation(status,
				() -> order.requestCancellation(order.version(), CancellationReasonMother.other(), clock));
	}

	@ParameterizedTest
	@EnumSource(names = { "PENDING", "REJECTED" })
	void requestCancellationRejectsOrdersThatAreNotConfirmed(OrderStatus status) {
		// Given an order that is still being processed or was rejected
		Order order = OrderMother.withStatus(OrderMother.random(), status);

		// When its cancellation is requested
		// Then it is rejected because of its status
		assertRejectedAsStatusNotAllowedToRequestCancellation(status,
				() -> order.requestCancellation(order.version(), CancellationReasonMother.random(), clock));
	}

	@Test
	void requestCancellationRejectsMissingReason() {
		// Given a confirmed order
		Order order = OrderMother.confirmed();

		// When its cancellation is requested without reason
		// Then it is rejected
		assertRejectedAsMissing("cancellationReason",
				() -> order.requestCancellation(order.version(), null, clock));
	}

	@Test
	void requestCancellationRejectsMissingVersion() {
		// Given a confirmed order
		Order order = OrderMother.confirmed();

		// When its cancellation is requested without the version the client read
		// Then it is rejected
		assertRejectedAsMissing("version",
				() -> order.requestCancellation(null, CancellationReasonMother.random(), clock));
	}

	@Test
	void cancelCancelsAnOrderWhoseCancellationWasRequested() {
		// Given an order whose cancellation was requested
		Order order = OrderMother.withStatus(OrderMother.random(), OrderStatus.CANCELLATION_REQUESTED);

		// When it is cancelled
		Result<Order, OrderEvent> result = order.cancel(clock);

		// Then it is cancelled with the same reason, it is updated now and keeps everything else
		assertCancelled(order, InstantMother.now(), result);
	}

	@Test
	void cancelEmitsOrderCancelled() {
		// Given an order whose cancellation was requested
		Order order = OrderMother.withStatus(OrderMother.random(), OrderStatus.CANCELLATION_REQUESTED);

		// When it is cancelled
		Result<Order, OrderEvent> result = order.cancel(clock);

		// Then the change is recorded by an OrderCancelled event with the reason
		assertCancelledEvent(result);
	}

	@Test
	void cancelDoesNotModifyTheOriginalOrder() {
		// Given an order whose cancellation was requested
		Order order = OrderMother.withStatus(OrderMother.random(), OrderStatus.CANCELLATION_REQUESTED);

		// When it is cancelled
		order.cancel(clock);

		// Then the original order is still waiting to be cancelled
		assertHasStatus(OrderStatus.CANCELLATION_REQUESTED, order);
	}

	@Test
	void cancelChangesNothingIfTheOrderIsAlreadyCancelled() {
		// Given a cancelled order
		Order order = OrderMother.withStatus(OrderMother.random(), OrderStatus.CANCELLED);

		// When it is cancelled again
		Result<Order, OrderEvent> result = order.cancel(clock);

		// Then the same order is returned, without an event
		assertUnchanged(order, result);
	}

	@ParameterizedTest
	@EnumSource(names = { "PENDING", "CONFIRMED", "REJECTED" })
	void cancelRejectsOrdersWhoseCancellationWasNotRequested(OrderStatus status) {
		// Given an order whose cancellation was not requested
		Order order = OrderMother.withStatus(OrderMother.random(), status);

		// When it is cancelled
		// Then it is rejected because of its status
		assertRejectedAsStatusNotAllowedToCancel(status, () -> order.cancel(clock));
	}

}
