package com.vromero.portfolio.inventory_service.adjustment;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAsReserved;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.AdjustmentOutboxEventAssertions.assertPublishedAsReserved;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.ReserveStockReplyAssertions.assertRepliedAsRejected;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.ReserveStockReplyAssertions.assertRepliedAsSucceeded;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertStoredAsReserved;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.messaging.kafka.DeadLetterAssertions.assertDeadLetter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertNothingPublished;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.inventory_service.AbstractEndToEndTest;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.StockChangesMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.messaging.kafka.ReserveStockMessageMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

/**
 * Use case: another service reserves units of several products with a command, {@code reserve-stock.v1} (ADR-0051).
 * Its request is the message, sent as its issuer does.
 * <p>
 * Every behaviour that can be observed: the units reserved, with the adjustment, its event and the reply, the
 * commands that are rejected, those already processed, and those that cannot be processed, sent to the dead letter
 * queue without a reply.
 */
class ReserveStockEndToEndTest extends AbstractEndToEndTest {

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Autowired
	private AdjustmentQueryRepository adjustmentQueryRepository;

	@Test
	void reservesTheUnitsOfSeveralProductsAndRepliesThatItSucceeded() {
		// Given a stock with some units already reserved, and another one without them
		Stock first = storedStock(5, 1);
		Stock second = storedStock(3, 0);
		UUID commandId = UUID.randomUUID();
		UUID adjustmentId = AdjustmentIdMother.validValue();

		// When a command reserves every unit available of both
		ProducerRecord<String, String> command = ReserveStockMessageMother.of(commandId, adjustmentId,
				Map.of(first.id(), 4, second.id(), 3));
		sendAndAwait(command);

		// Then they are reserved in their stocks
		Stock storedFirst = stored(first);
		assertStoredAsReserved(first, 5, storedFirst);
		assertStoredAsReserved(second, 3, stored(second));

		// And a single pending adjustment is stored, with the id of the command, and published
		Map<ProductId, Integer> changes = Map.of(first.id(), -4, second.id(), -3);
		Adjustment adjustment = adjustmentQueryRepository.findById(AdjustmentId.of(adjustmentId)).orElseThrow();
		assertStoredAsReserved(StockChangesMother.of(changes), storedFirst.updatedAt().value(), adjustment);
		assertPublishedAsReserved(adjustment, changes, outboxEventReader.findByAggregateId(adjustmentId));

		// And its issuer is told that it succeeded
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@Test
	void discardsACommandAlreadyProcessed() {
		// Given a command that reserved some units
		Stock stock = storedStock(5, 0);
		UUID commandId = UUID.randomUUID();
		UUID adjustmentId = AdjustmentIdMother.validValue();
		ProducerRecord<String, String> command = ReserveStockMessageMother.of(commandId, adjustmentId,
				Map.of(stock.id(), 2));
		sendAndAwait(command);
		Stock reserved = stored(stock);
		List<OutboxEventEntity> published = outboxEventReader.findByAggregateId(adjustmentId);

		// When it is received again
		sendAndAwait(command);

		// Then it is discarded: nothing changes, nothing is published, there is no second reply, and it is not a failure
		assertSameState(reserved, stored(stock));
		assertNothingPublished(published, outboxEventReader.findByAggregateId(adjustmentId));
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();
	}

	@Test
	void reservesNoneWhenOneHasNotEnoughUnitsAvailable() {
		// Given a stock with enough units, and another one with 5, 3 of them already reserved
		Stock enough = storedStock(5, 0);
		Stock insufficient = storedStock(5, 3);
		UUID commandId = UUID.randomUUID();
		UUID adjustmentId = AdjustmentIdMother.validValue();

		// When a command reserves 3 units of both
		ProducerRecord<String, String> command = ReserveStockMessageMother.of(commandId, adjustmentId,
				Map.of(enough.id(), 3, insufficient.id(), 3));
		sendAndAwait(command);

		// Then its issuer is told that it was rejected, naming the second one, and it is not a failure
		assertRepliedAsRejected(command, "stock.insufficient", "stock of product " + insufficient.id()
				+ " has 2 units, so it cannot be changed by -3", outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();

		// And none of them is reserved
		assertNotReserved(enough, adjustmentId);
		assertNotReserved(insufficient, adjustmentId);
	}

	@Test
	void reservesNoneWhenAProductHasNoStock() {
		// Given a stock, and a product without one
		Stock stock = storedStock(5, 0);
		ProductId unknown = ProductIdMother.random();
		UUID commandId = UUID.randomUUID();
		UUID adjustmentId = AdjustmentIdMother.validValue();

		// When a command reserves units of both
		ProducerRecord<String, String> command = ReserveStockMessageMother.of(commandId, adjustmentId,
				Map.of(stock.id(), 1, unknown, 1));
		sendAndAwait(command);

		// Then its issuer is told that it was rejected, naming the product, and it is not a failure
		assertRepliedAsRejected(command, "stock.not-found", "stock does not exist for products: " + unknown,
				outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();

		// And the stock is not reserved
		assertNotReserved(stock, adjustmentId);
	}

	@Test
	void rejectsNegativeUnits() {
		// Given a stock
		Stock stock = storedStock(5, 0);
		UUID commandId = UUID.randomUUID();
		UUID adjustmentId = AdjustmentIdMother.validValue();

		// When a command reserves a negative number of units
		ProducerRecord<String, String> command = ReserveStockMessageMother.of(commandId, adjustmentId,
				Map.of(stock.id(), -2));
		sendAndAwait(command);

		// Then its issuer is told that it was rejected, and the stock does not change
		assertRepliedAsRejected(command, "adjustment.not-an-exit",
				"adjustment must have a negative change, but was 2", outboxReplyReader.findByCommandId(commandId));
		assertNotReserved(stock, adjustmentId);
	}

	@Test
	void discardsARejectedCommandReceivedAgainOnceItCouldSucceed() {
		// Given a command rejected because its product had no stock, which has it now
		ProductId productId = ProductIdMother.random();
		UUID commandId = UUID.randomUUID();
		UUID adjustmentId = AdjustmentIdMother.validValue();
		ProducerRecord<String, String> command = ReserveStockMessageMother.of(commandId, adjustmentId,
				Map.of(productId, 1));
		sendAndAwait(command);
		Stock stock = storedStock(StockMother.withId(StockMother.withUnits(StockMother.random(), 5, 0), productId));

		// When it is received again
		sendAndAwait(command);

		// Then it is discarded: its issuer already knows that it was rejected, and nothing is reserved
		assertRepliedAsRejected(command, "stock.not-found", "stock does not exist for products: " + productId,
				outboxReplyReader.findByCommandId(commandId));
		assertNotReserved(stock, adjustmentId);
		assertThat(deadLettersOf(command)).isEmpty();
	}

	@ParameterizedTest
	@MethodSource("messagesThatCannotBeProcessed")
	void sendsToTheDeadLetterQueueAMessageThatCannotBeProcessed(ProducerRecord<String, String> message,
			String expectedReason) {
		// When a message with a missing or invalid part is received
		sendAndAwait(message);

		// Then it is sent to the dead letter queue as it was received, with the reason
		assertDeadLetter(message, expectedReason, deadLettersOf(message));
	}

	static Stream<Arguments> messagesThatCannotBeProcessed() {
		UUID unreadable = UUID.randomUUID();
		UUID withoutKey = UUID.randomUUID();
		UUID productId = ProductIdMother.validValue();
		UUID nonVersion4 = ProductIdMother.nonVersion4Value();
		return Stream.of(
				arguments(named("no adjustment id", ReserveStockMessageMother.withAdjustmentId(null)),
						"adjustmentId must not be null"),
				arguments(named("an adjustment id not of version 4",
						ReserveStockMessageMother.withAdjustmentId(nonVersion4)),
						"adjustmentId must be a version 4 UUID, but was version 3: " + nonVersion4),
				arguments(named("no products", ReserveStockMessageMother.withoutProducts()),
						"changes must not be null"),
				arguments(named("an empty list of products", ReserveStockMessageMother.withAnEmptyListOfProducts()),
						"changes must not be empty"),
				arguments(named("a repeated product", ReserveStockMessageMother.withRepeatedProduct(productId)),
						"products must not repeat a product, but repeated " + productId),
				arguments(named("no product id", ReserveStockMessageMother.withProduct(null, 1)),
						"productId must not be null"),
				arguments(named("a product id not of version 4", ReserveStockMessageMother.withProduct(nonVersion4, 1)),
						"productId must be a version 4 UUID, but was version 3: " + nonVersion4),
				arguments(named("no units", ReserveStockMessageMother.withProduct(productId, null)),
						"change must not be null"),
				arguments(named("zero units", ReserveStockMessageMother.withProduct(productId, 0)),
						"change must not be zero"),
				arguments(named("an unreadable payload", ReserveStockMessageMother.withUnreadablePayload(unreadable)),
						"The command " + unreadable + " cannot be read"),
				arguments(named("no key", ReserveStockMessageMother.withoutKey(withoutKey)),
						"The command " + withoutKey + " has no key"),
				arguments(named("a command id that is not a UUID", ReserveStockMessageMother.withCommandId("command-1")),
						"The command command-1 cannot be read"),
				arguments(named("no command id", ReserveStockMessageMother.withoutHeader("id")),
						"The message has no header id"),
				arguments(named("no command type", ReserveStockMessageMother.withoutHeader("commandType")),
						"The message has no header commandType"),
				arguments(named("no topic for the reply", ReserveStockMessageMother.withoutHeader("replyTo")),
						"The message has no header replyTo"),
				arguments(named("a topic for the reply that does not exist",
						ReserveStockMessageMother.withReplyTo("unknown-service.replies")),
						"The topic for the reply, unknown-service.replies, does not exist"),
				arguments(named("a topic for the reply with an invalid name",
						ReserveStockMessageMother.withReplyTo("order service")),
						"The topic for the reply, order service, does not exist"),
				arguments(named("an unknown command", ReserveStockMessageMother.withCommandType("count-stock.v1")),
						"The command count-stock.v1 is not processed by this service"));
	}

	@Test
	void doesNotReplyToACommandThatCannotBeProcessed() {
		// Given a command with an invalid part
		UUID commandId = UUID.randomUUID();
		UUID adjustmentId = AdjustmentIdMother.validValue();
		Stock stock = storedStock(5, 0);

		// When it is received
		sendAndAwait(ReserveStockMessageMother.of(commandId, adjustmentId, Map.of(stock.id(), 0)));

		// Then nothing changes, and its issuer gets no reply
		assertNotReserved(stock, adjustmentId);
		assertThat(outboxReplyReader.findByCommandId(commandId)).isEmpty();
	}

	/** Stores a new stock with those units, some of them reserved, and reads it back, as it is stored. */
	private Stock storedStock(int quantity, int reserved) {
		return storedStock(StockMother.withUnits(StockMother.random(), quantity, reserved));
	}

	private Stock storedStock(Stock stock) {
		stockRepository.save(StockMother.withVersion(stock, null));
		return stored(stock);
	}

	private Stock stored(Stock stock) {
		return stockQueryRepository.findById(stock.id()).orElseThrow();
	}

	/** The stock is as it was first stored, and there is no adjustment with that id nor any event of it. */
	private void assertNotReserved(Stock stock, UUID adjustmentId) {
		assertSameState(stock, stored(stock));
		assertThat(adjustmentQueryRepository.findById(AdjustmentId.of(adjustmentId))).isEmpty();
		assertNothingPublished(List.of(), outboxEventReader.findByAggregateId(adjustmentId));
	}

}
