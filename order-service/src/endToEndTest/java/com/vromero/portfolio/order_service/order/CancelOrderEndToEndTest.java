package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertSameState;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertStoredAsCancelled;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.CancelOrderReplyAssertions.assertRepliedAsRejected;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.CancelOrderReplyAssertions.assertRepliedAsSucceeded;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertPublishedAsCancelled;
import static com.vromero.portfolio.shared_kernel.utils.assertions.messaging.kafka.DeadLetterAssertions.assertDeadLetter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertNothingPublished;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.order_service.AbstractEndToEndTest;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.order_service.utils.mothers.order.messaging.kafka.CancelOrderMessageMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

/**
 * Use case: another service cancels an order with a command, {@code cancel-order.v1} (ADR-0051). Its request is
 * the message, sent as its issuer does.
 * <p>
 * Every behaviour that can be observed: the order cancelled, with its event and the reply, the commands that change
 * nothing, those that are rejected, and those that cannot be processed, sent to the dead letter queue without a
 * reply. The messages without a key or a header are tested in the shared kernel, whose listener reads them.
 */
class CancelOrderEndToEndTest extends AbstractEndToEndTest {

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Test
	void cancelsTheOrderWhoseCancellationWasRequestedAndRepliesThatItSucceeded() {
		// Given an order whose cancellation was requested
		Order requested = storedOrder(OrderStatus.CANCELLATION_REQUESTED);
		List<OutboxEventEntity> events = published(requested);
		UUID commandId = UUID.randomUUID();

		// When a command cancels it
		ProducerRecord<String, String> command = CancelOrderMessageMother.of(commandId, requested.id().value());
		sendAndAwait(command);

		// Then it is stored as cancelled, with the reason of its request, and published
		Order cancelled = stored(requested);
		assertStoredAsCancelled(requested, cancelled);
		assertPublishedAsCancelled(cancelled, events, published(requested));

		// And its issuer is told that it succeeded
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@Test
	void discardsACommandAlreadyProcessed() {
		// Given a command that cancelled an order
		Order requested = storedOrder(OrderStatus.CANCELLATION_REQUESTED);
		UUID commandId = UUID.randomUUID();
		ProducerRecord<String, String> command = CancelOrderMessageMother.of(commandId, requested.id().value());
		sendAndAwait(command);
		Order cancelled = stored(requested);
		List<OutboxEventEntity> events = published(requested);

		// When it is received again
		sendAndAwait(command);

		// Then it is discarded: nothing changes, there is no second reply, and it is not a failure
		assertUnchanged(cancelled, events);
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();
	}

	@Test
	void changesNothingWhenItIsAlreadyCancelledAndRepliesThatItSucceeded() {
		// Given an order already cancelled
		Order cancelled = storedOrder(OrderStatus.CANCELLED);
		List<OutboxEventEntity> events = published(cancelled);
		UUID commandId = UUID.randomUUID();

		// When another command cancels it
		ProducerRecord<String, String> command = CancelOrderMessageMother.of(commandId, cancelled.id().value());
		sendAndAwait(command);

		// Then nothing changes, and its issuer is told that it succeeded
		assertUnchanged(cancelled, events);
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@ParameterizedTest
	@EnumSource(names = { "PENDING", "CONFIRMED", "REJECTED" })
	void rejectsAnOrderWhoseCancellationWasNotRequested(OrderStatus status) {
		// Given an order whose cancellation was not requested
		Order order = storedOrder(status);
		List<OutboxEventEntity> events = published(order);
		UUID commandId = UUID.randomUUID();

		// When a command cancels it
		ProducerRecord<String, String> command = CancelOrderMessageMother.of(commandId, order.id().value());
		sendAndAwait(command);

		// Then its issuer is told that it was rejected, and it is not a failure
		assertRepliedAsRejected(command, "order.status-not-allowed", "order cannot be cancelled in status " + status,
				outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();

		// And nothing changes
		assertUnchanged(order, events);
	}

	@Test
	void rejectsAnOrderThatDoesNotExist() {
		// Given the id of an order that is not stored
		UUID unknown = OrderIdMother.validValue();
		UUID commandId = UUID.randomUUID();

		// When a command cancels it
		ProducerRecord<String, String> command = CancelOrderMessageMother.of(commandId, unknown);
		sendAndAwait(command);

		// Then its issuer is told that it was rejected, and it is not a failure
		assertRepliedAsRejected(command, "order.not-found", "order " + unknown + " does not exist",
				outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();
		assertNothingPublished(List.of(), outboxEventReader.findByAggregateId(unknown));
	}

	@ParameterizedTest
	@MethodSource("commandsThatCannotBeProcessed")
	void sendsToTheDeadLetterQueueACommandThatCannotBeProcessed(UUID commandId, ProducerRecord<String, String> command,
			String expectedReason) {
		// Given a command without a valid order id, or that cannot be read
		// When it is received
		sendAndAwait(command);

		// Then it is sent to the dead letter queue as it was received, with the reason, and its issuer gets no reply
		assertDeadLetter(command, expectedReason, deadLettersOf(command));
		assertThat(outboxReplyReader.findByCommandId(commandId)).isEmpty();
	}

	static Stream<Arguments> commandsThatCannotBeProcessed() {
		UUID withoutOrder = UUID.randomUUID();
		UUID withInvalidOrder = UUID.randomUUID();
		UUID unreadable = UUID.randomUUID();
		UUID nonVersion4 = OrderIdMother.nonVersion4Value();
		return Stream.of(
				arguments(withoutOrder, named("no order id", CancelOrderMessageMother.of(withoutOrder, null)),
						"orderId must not be null"),
				arguments(withInvalidOrder, named("an order id not of version 4",
						CancelOrderMessageMother.of(withInvalidOrder, nonVersion4)),
						"orderId must be a version 4 UUID, but was version 3: " + nonVersion4),
				arguments(unreadable, named("an unreadable payload",
						CancelOrderMessageMother.withUnreadablePayload(unreadable)),
						"The command " + unreadable + " cannot be read"));
	}

	/** Stores a new order in that status, and reads it back, as it is stored. */
	private Order storedOrder(OrderStatus status) {
		Order order = OrderMother.withStatus(OrderMother.random(), status);
		return stored(orderRepository.save(OrderMother.withVersion(order, null)));
	}

	private Order stored(Order order) {
		return orderQueryRepository.findById(order.id()).orElseThrow();
	}

	private List<OutboxEventEntity> published(Order order) {
		return outboxEventReader.findByAggregateId(order.id().value());
	}

	/** The order is as it was, and no other event of it was published. */
	private void assertUnchanged(Order order, List<OutboxEventEntity> events) {
		assertSameState(order, stored(order));
		assertNothingPublished(events, published(order));
	}

}
