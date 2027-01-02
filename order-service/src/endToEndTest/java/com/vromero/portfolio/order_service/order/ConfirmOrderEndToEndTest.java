package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertSameState;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertStoredAsConfirmed;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.ConfirmOrderReplyAssertions.assertRepliedAsRejected;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.ConfirmOrderReplyAssertions.assertRepliedAsSucceeded;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertPublishedAsConfirmed;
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
import com.vromero.portfolio.order_service.utils.mothers.order.messaging.kafka.ConfirmOrderMessageMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

/**
 * Use case: another service confirms an order with a command, {@code confirm-order.v1} (ADR-0051). Its request is
 * the message, sent as its issuer does.
 * <p>
 * Every behaviour that can be observed: the order confirmed, with its event and the reply, the commands that change
 * nothing, those that are rejected, and those that cannot be processed, sent to the dead letter queue without a
 * reply. The messages without a key or a header are tested in the shared kernel, whose listener reads them.
 */
class ConfirmOrderEndToEndTest extends AbstractEndToEndTest {

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Test
	void confirmsThePendingOrderAndRepliesThatItSucceeded() {
		// Given a pending order
		Order pending = storedOrder(OrderStatus.PENDING);
		List<OutboxEventEntity> events = published(pending);
		UUID commandId = UUID.randomUUID();

		// When a command confirms it
		ProducerRecord<String, String> command = ConfirmOrderMessageMother.of(commandId, pending.id().value());
		sendAndAwait(command);

		// Then it is stored as confirmed, and published
		Order confirmed = stored(pending);
		assertStoredAsConfirmed(pending, confirmed);
		assertPublishedAsConfirmed(confirmed, events, published(pending));

		// And its issuer is told that it succeeded
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@Test
	void discardsACommandAlreadyProcessed() {
		// Given a command that confirmed an order
		Order pending = storedOrder(OrderStatus.PENDING);
		UUID commandId = UUID.randomUUID();
		ProducerRecord<String, String> command = ConfirmOrderMessageMother.of(commandId, pending.id().value());
		sendAndAwait(command);
		Order confirmed = stored(pending);
		List<OutboxEventEntity> events = published(pending);

		// When it is received again
		sendAndAwait(command);

		// Then it is discarded: nothing changes, there is no second reply, and it is not a failure
		assertUnchanged(confirmed, events);
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();
	}

	@Test
	void changesNothingWhenItIsAlreadyConfirmedAndRepliesThatItSucceeded() {
		// Given an order already confirmed
		Order confirmed = storedOrder(OrderStatus.CONFIRMED);
		List<OutboxEventEntity> events = published(confirmed);
		UUID commandId = UUID.randomUUID();

		// When another command confirms it
		ProducerRecord<String, String> command = ConfirmOrderMessageMother.of(commandId, confirmed.id().value());
		sendAndAwait(command);

		// Then nothing changes, and its issuer is told that it succeeded
		assertUnchanged(confirmed, events);
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@ParameterizedTest
	@EnumSource(names = { "REJECTED", "CANCELLATION_REQUESTED", "CANCELLED" })
	void rejectsAnOrderThatIsNoLongerPending(OrderStatus status) {
		// Given an order that was rejected, or whose cancellation was requested
		Order order = storedOrder(status);
		List<OutboxEventEntity> events = published(order);
		UUID commandId = UUID.randomUUID();

		// When a command confirms it
		ProducerRecord<String, String> command = ConfirmOrderMessageMother.of(commandId, order.id().value());
		sendAndAwait(command);

		// Then its issuer is told that it was rejected, and it is not a failure
		assertRepliedAsRejected(command, "order.status-not-allowed", "order cannot be confirmed in status " + status,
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

		// When a command confirms it
		ProducerRecord<String, String> command = ConfirmOrderMessageMother.of(commandId, unknown);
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
				arguments(withoutOrder, named("no order id", ConfirmOrderMessageMother.of(withoutOrder, null)),
						"orderId must not be null"),
				arguments(withInvalidOrder, named("an order id not of version 4",
						ConfirmOrderMessageMother.of(withInvalidOrder, nonVersion4)),
						"orderId must be a version 4 UUID, but was version 3: " + nonVersion4),
				arguments(unreadable, named("an unreadable payload",
						ConfirmOrderMessageMother.withUnreadablePayload(unreadable)),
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
