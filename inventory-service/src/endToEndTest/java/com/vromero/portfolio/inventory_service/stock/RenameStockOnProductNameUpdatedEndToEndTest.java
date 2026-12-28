package com.vromero.portfolio.inventory_service.stock;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertStoredAsRenamed;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.messaging.kafka.DeadLetterAssertions.assertDeadLetter;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox.StockOutboxEventAssertions.assertPublishedAsRenamed;
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertNothingPublished;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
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
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.messaging.kafka.ProductUpdatedMessageMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

/**
 * Use case: the stock of a product is renamed when catalog-service publishes that the name of the product was
 * updated, {@code product.updated.v1} (ADR-0051). Its request is the message, sent as catalog-service does.
 * <p>
 * Every behaviour that can be observed: the stock renamed and its event, the events that change nothing, and
 * those that cannot be processed, sent to the dead letter queue. The headers of the message are read in the
 * same way for every event, and are tested in {@link RegisterStockOnProductCreatedEndToEndTest}.
 */
class RenameStockOnProductNameUpdatedEndToEndTest extends AbstractEndToEndTest {

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Test
	void renamesTheStockOfTheProduct() {
		// Given a stock
		Stock stored = storedStock();
		UUID productId = stored.id().value();
		List<OutboxEventEntity> published = outboxEventReader.findByAggregateId(productId);

		// When the event of the change of name of its product is received
		sendAndAwait(ProductUpdatedMessageMother.withName(productId, "Backpack"));

		// Then the stock has the new name and keeps everything else, and the change is published
		Stock renamed = stockOf(productId);
		assertStoredAsRenamed(stored, "Backpack", renamed);
		assertPublishedAsRenamed(renamed, published, outboxEventReader.findByAggregateId(productId));
	}

	@Test
	void discardsAnEventAlreadyProcessedWithoutUndoingALaterChange() {
		// Given a stock renamed by an event, and then by another one
		UUID eventId = UUID.randomUUID();
		UUID productId = storedStock().id().value();
		ProducerRecord<String, String> first = ProductUpdatedMessageMother.withName(eventId, productId, "Backpack");
		sendAndAwait(first);
		sendAndAwait(ProductUpdatedMessageMother.withName(productId, "Large backpack"));
		Stock stored = stockOf(productId);
		List<OutboxEventEntity> published = outboxEventReader.findByAggregateId(productId);

		// When the first event is received again
		sendAndAwait(first);

		// Then it is discarded: the stock keeps the last name, nothing is published, and it is not a failure
		assertNothingChanged(stored, published, first);
	}

	@ParameterizedTest
	@MethodSource("updatesThatDoNotChangeTheName")
	void changesNothingWhenTheNameIsNotAnotherOne(Function<Stock, ProducerRecord<String, String>> update) {
		// Given a stock
		Stock stored = storedStock();
		List<OutboxEventEntity> published = outboxEventReader.findByAggregateId(stored.id().value());

		// When an update of its product that does not change its name is received
		ProducerRecord<String, String> message = update.apply(stored);
		sendAndAwait(message);

		// Then nothing changes, nothing is published, and it is not a failure
		assertNothingChanged(stored, published, message);
	}

	static Stream<Arguments> updatesThatDoNotChangeTheName() {
		Function<Stock, ProducerRecord<String, String>> withoutName =
				stock -> ProductUpdatedMessageMother.withoutName(stock.id().value());
		Function<Stock, ProducerRecord<String, String>> sameName =
				stock -> ProductUpdatedMessageMother.withName(stock.id().value(), stock.productName().value());
		return Stream.of(
				arguments(named("an update of other parts", withoutName)),
				arguments(named("the name it already has", sameName)));
	}

	@Test
	void rejectsAProductWithoutAStock() {
		// Given a product without a stock
		UUID productId = ProductIdMother.validValue();

		// When the event of its change of name is received
		ProducerRecord<String, String> message = ProductUpdatedMessageMother.withName(productId, "Backpack");
		sendAndAwait(message);

		// Then it is sent to the dead letter queue, and no stock is created
		assertDeadLetter(message, "stock does not exist for products: " + productId, deadLettersOf(message));
		assertThat(stockQueryRepository.findById(ProductId.of(productId))).isEmpty();
		assertThat(outboxEventReader.findByAggregateId(productId)).isEmpty();
	}

	@ParameterizedTest
	@MethodSource("invalidNames")
	void rejectsAnInvalidName(String name, String expectedReason) {
		// Given a stock
		Stock stored = storedStock();
		List<OutboxEventEntity> published = outboxEventReader.findByAggregateId(stored.id().value());

		// When an event with an invalid name is received
		ProducerRecord<String, String> message = ProductUpdatedMessageMother.withName(stored.id().value(), name);
		sendAndAwait(message);

		// Then it is sent to the dead letter queue with the reason, and the stock does not change
		assertDeadLetter(message, expectedReason, deadLettersOf(message));
		assertSameState(stored, stockOf(stored.id().value()));
		assertNothingPublished(published, outboxEventReader.findByAggregateId(stored.id().value()));
	}

	static Stream<Arguments> invalidNames() {
		return Stream.of(
				arguments(named("blank", ProductNameMother.blankValue()), "productName must not be blank"),
				arguments(named("too long", ProductNameMother.tooLongValue()),
						"productName must have at most 100 characters, but had 101"),
				arguments(named("of several lines", ProductNameMother.multiLineValue()),
						"productName must be a single line"));
	}

	@ParameterizedTest
	@MethodSource("messagesWithoutAValidProduct")
	void sendsToTheDeadLetterQueueAMessageWithoutAValidProduct(ProducerRecord<String, String> message,
			String expectedReason) {
		// When a message that does not tell which product was updated is received
		sendAndAwait(message);

		// Then it is sent to the dead letter queue as it was received, with the reason
		assertDeadLetter(message, expectedReason, deadLettersOf(message));
	}

	static Stream<Arguments> messagesWithoutAValidProduct() {
		UUID eventId = UUID.randomUUID();
		UUID nonVersion4 = ProductIdMother.nonVersion4Value();
		return Stream.of(
				arguments(named("no product id", ProductUpdatedMessageMother.withoutProductId()),
						"productId must not be null"),
				arguments(named("a product id not of version 4",
						ProductUpdatedMessageMother.withName(nonVersion4, "Backpack")),
						"productId must be a version 4 UUID, but was version 3: " + nonVersion4),
				arguments(named("an unreadable payload", ProductUpdatedMessageMother.withUnreadablePayload(eventId)),
						"The event " + eventId + " cannot be read"));
	}

	private void assertNothingChanged(Stock expected, List<OutboxEventEntity> published,
			ProducerRecord<String, String> message) {
		UUID productId = expected.id().value();
		assertSameState(expected, stockOf(productId));
		assertNothingPublished(published, outboxEventReader.findByAggregateId(productId));
		assertThat(deadLettersOf(message)).isEmpty();
	}

	/** Stores a new stock and reads it back, as it is stored. */
	private Stock storedStock() {
		Stock stock = StockMother.withVersion(StockMother.random(), null);
		stockRepository.save(stock);
		return stockOf(stock.id().value());
	}

	private Stock stockOf(UUID productId) {
		return stockQueryRepository.findById(ProductId.of(productId)).orElseThrow();
	}

}
