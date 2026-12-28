package com.vromero.portfolio.inventory_service.stock;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertStoredAsRegistered;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.messaging.kafka.DeadLetterAssertions.assertDeadLetter;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox.StockOutboxEventAssertions.assertRegistered;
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
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.inventory_service.AbstractEndToEndTest;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.messaging.kafka.ProductCreatedMessageMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

/**
 * Use case: the stock of a product is registered when catalog-service publishes that the product was created,
 * {@code product.created.v1} (ADR-0051). Its request is the message, sent as catalog-service does.
 * <p>
 * Every behaviour that can be observed: the stock registered and its event, the events that change nothing, and
 * those that cannot be processed, sent to the dead letter queue.
 */
class RegisterStockOnProductCreatedEndToEndTest extends AbstractEndToEndTest {

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Test
	void registersTheStockOfTheProductWithoutUnits() {
		// Given a product without a stock
		UUID productId = ProductIdMother.validValue();
		String name = ProductNameMother.validValue();

		// When the event of its creation is received
		sendAndAwait(ProductCreatedMessageMother.of(productId, name));

		// Then its stock is registered with its name and without units
		Stock stored = stockOf(productId);
		assertStoredAsRegistered(productId, name, stored);

		// And its registration is published
		List<OutboxEventEntity> published = outboxEventReader.findByAggregateId(productId);
		assertThat(published).hasSize(1);
		assertRegistered(stored, published.getFirst());
	}

	@Test
	void discardsAnEventAlreadyProcessed() {
		// Given a stock registered by an event
		UUID eventId = UUID.randomUUID();
		UUID productId = ProductIdMother.validValue();
		sendAndAwait(ProductCreatedMessageMother.of(eventId, productId, "Running shoes"));
		Stock stored = stockOf(productId);
		List<OutboxEventEntity> published = outboxEventReader.findByAggregateId(productId);

		// When the event is received again, with another name, which would be rejected if it were processed
		ProducerRecord<String, String> repeated = ProductCreatedMessageMother.of(eventId, productId, "Backpack");
		sendAndAwait(repeated);

		// Then it is discarded: nothing changes, nothing is published, and it is not a failure
		assertSameState(stored, stockOf(productId));
		assertNothingPublished(published, outboxEventReader.findByAggregateId(productId));
		assertThat(deadLettersOf(repeated)).isEmpty();
	}

	@Test
	void changesNothingWhenTheProductAlreadyHasAStockWithThatName() {
		// Given a stock with units
		Stock stored = storedStock();

		// When another event tells that its product was created, with the same name
		ProducerRecord<String, String> message = ProductCreatedMessageMother.of(stored.id().value(),
				stored.productName().value());
		sendAndAwait(message);

		// Then the stock keeps its units, nothing is published, and it is not a failure
		assertSameState(stored, stockOf(stored.id().value()));
		assertThat(outboxEventReader.findByAggregateId(stored.id().value())).isEmpty();
		assertThat(deadLettersOf(message)).isEmpty();
	}

	@Test
	void rejectsAProductThatAlreadyHasAStockWithAnotherName() {
		// Given a stock with units
		Stock stored = storedStock();
		UUID productId = stored.id().value();

		// When an event tells that its product was created with another name
		ProducerRecord<String, String> message = ProductCreatedMessageMother.of(productId, "Another name");
		sendAndAwait(message);

		// Then it is sent to the dead letter queue, and the stock does not change
		assertDeadLetter(message, "stock of product " + productId + " is already registered with the name '"
				+ stored.productName().value() + "', so it cannot be registered with the name 'Another name'",
				deadLettersOf(message));
		assertSameState(stored, stockOf(productId));
		assertThat(outboxEventReader.findByAggregateId(productId)).isEmpty();
	}

	@ParameterizedTest
	@MethodSource("messagesThatCannotBeProcessed")
	void sendsToTheDeadLetterQueueAMessageThatCannotBeProcessed(ProducerRecord<String, String> message,
			String expectedReason) {
		// When a message with a missing or invalid part is received
		sendAndAwait(message);

		// Then it is sent to the dead letter queue as it was received, with the reason
		assertDeadLetter(message, expectedReason, deadLettersOf(message));

		// And no stock is registered, so nothing is published
		assertThat(outboxEventReader.findByAggregateId(UUID.fromString(message.key()))).isEmpty();
	}

	static Stream<Arguments> messagesThatCannotBeProcessed() {
		UUID eventId = UUID.randomUUID();
		UUID nonVersion4 = ProductIdMother.nonVersion4Value();
		return Stream.of(
				arguments(named("no product id", ProductCreatedMessageMother.withoutProductId()),
						"productId must not be null"),
				arguments(named("a product id not of version 4", withProductId(nonVersion4)),
						"productId must be a version 4 UUID, but was version 3: " + nonVersion4),
				arguments(named("no name", withName(null)), "productName must not be null"),
				arguments(named("a blank name", withName(ProductNameMother.blankValue())),
						"productName must not be blank"),
				arguments(named("a name too long", withName(ProductNameMother.tooLongValue())),
						"productName must have at most 100 characters, but had 101"),
				arguments(named("a name of several lines", withName(ProductNameMother.multiLineValue())),
						"productName must be a single line"),
				arguments(named("an unreadable payload", ProductCreatedMessageMother.withUnreadablePayload(eventId)),
						"The event " + eventId + " cannot be read"),
				arguments(named("an event id that is not a UUID", ProductCreatedMessageMother.withEventId("event-1")),
						"The event event-1 cannot be read"),
				arguments(named("no event id", ProductCreatedMessageMother.withoutHeader("id")),
						"The message has no header id"),
				arguments(named("no event type", ProductCreatedMessageMother.withoutHeader("eventType")),
						"The message has no header eventType"));
	}

	private static ProducerRecord<String, String> withName(String name) {
		return ProductCreatedMessageMother.of(ProductIdMother.validValue(), name);
	}

	private static ProducerRecord<String, String> withProductId(UUID productId) {
		return ProductCreatedMessageMother.of(productId, ProductNameMother.validValue());
	}

	/** Stores a new stock with units and reads it back, as it is stored. */
	private Stock storedStock() {
		Stock stock = StockMother.withVersion(StockMother.withQuantity(StockMother.random(), QuantityMother.of(7)), null);
		stockRepository.save(stock);
		return stockOf(stock.id().value());
	}

	private Stock stockOf(UUID productId) {
		return stockQueryRepository.findById(ProductId.of(productId)).orElseThrow();
	}

}
