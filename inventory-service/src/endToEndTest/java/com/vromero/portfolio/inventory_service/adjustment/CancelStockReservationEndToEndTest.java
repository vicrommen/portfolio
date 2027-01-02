package com.vromero.portfolio.inventory_service.adjustment;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAs;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAsCancelled;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.AdjustmentOutboxEventAssertions.assertPublishedAsCancelled;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.CancelStockReservationReplyAssertions.assertRepliedAsRejected;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.CancelStockReservationReplyAssertions.assertRepliedAsSucceeded;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertStoredAsAdjusted;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertStoredAsCancelled;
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
import org.springframework.transaction.support.TransactionTemplate;

import com.vromero.portfolio.inventory_service.AbstractEndToEndTest;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentQueryRepository;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentRepository;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.StockChangesMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.messaging.kafka.CancelStockReservationMessageMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Use case: another service makes the units that it reserved available again with a command,
 * {@code cancel-stock-reservation.v1} (ADR-0051). Its request is the message, sent as its issuer does.
 * <p>
 * Every behaviour that can be observed: the units available again, whether they were reserved or had already
 * left, with the adjustment, its event and the reply, the commands that change nothing, those that are rejected, and those that cannot be processed, sent to the
 * dead letter queue without a reply. The messages without a header or that cannot be read are tested in
 * {@link ReserveStockEndToEndTest}, since they are the same for every command (ADR-0118).
 */
class CancelStockReservationEndToEndTest extends AbstractEndToEndTest {

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Autowired
	private AdjustmentRepository adjustmentRepository;

	@Autowired
	private AdjustmentQueryRepository adjustmentQueryRepository;

	@Autowired
	private TransactionTemplate transaction;

	@Test
	void makesTheReservedUnitsAvailableAgainAndRepliesThatItSucceeded() {
		// Given a reservation of some units of a stock, which has another one reserved, and of every unit of another
		Stock first = storedStock(5, 1);
		Stock second = storedStock(3, 0);
		Adjustment reservation = storedReservation(StockChangesMother.of(first, -3, second, -3));
		Stock reservedFirst = stored(first);
		Stock reservedSecond = stored(second);
		UUID commandId = UUID.randomUUID();

		// When a command cancels it
		ProducerRecord<String, String> command = CancelStockReservationMessageMother.of(commandId,
				reservation.id().value());
		sendAndAwait(command);

		// Then its units stay in the stocks and are no longer reserved, unlike the one that it did not reserve
		assertStoredAsCancelled(reservedFirst, 1, stored(first));
		assertStoredAsCancelled(reservedSecond, 0, stored(second));

		// And the adjustment is stored as cancelled, and published
		Adjustment cancelled = stored(reservation);
		assertStoredAsCancelled(reservation, cancelled);
		assertPublishedAsCancelled(cancelled, Map.of(first.id(), -3, second.id(), -3), published(reservation));

		// And its issuer is told that it succeeded
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@Test
	void discardsACommandAlreadyProcessed() {
		// Given a command that cancelled a reservation
		Stock stock = storedStock(5, 0);
		Adjustment reservation = storedReservation(StockChangesMother.of(stock, -2));
		UUID commandId = UUID.randomUUID();
		ProducerRecord<String, String> command = CancelStockReservationMessageMother.of(commandId,
				reservation.id().value());
		sendAndAwait(command);
		Adjustment cancelled = stored(reservation);
		Stock released = stored(stock);
		List<OutboxEventEntity> published = published(reservation);

		// When it is received again
		sendAndAwait(command);

		// Then it is discarded: nothing changes, there is no second reply, and it is not a failure
		assertUnchanged(cancelled, released, published);
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();
	}

	@Test
	void changesNothingWhenItIsAlreadyCancelledAndRepliesThatItSucceeded() {
		// Given a reservation already cancelled
		Stock stock = storedStock(5, 0);
		Adjustment cancelled = storedAsCancelled(storedReservation(StockChangesMother.of(stock, -2)));
		Stock released = stored(stock);
		UUID commandId = UUID.randomUUID();

		// When another command cancels it
		ProducerRecord<String, String> command = CancelStockReservationMessageMother.of(commandId,
				cancelled.id().value());
		sendAndAwait(command);

		// Then nothing changes, and its issuer is told that it succeeded
		assertUnchanged(cancelled, released, List.of());
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@Test
	void returnsTheUnitsOfAConfirmedReservationToTheStocksAndRepliesThatItSucceeded() {
		// Given a confirmed reservation of some units of a stock, which has another one reserved, and of every unit
		// of another
		Stock first = storedStock(5, 1);
		Stock second = storedStock(3, 0);
		Adjustment confirmed = storedAsConfirmed(
				storedReservation(StockChangesMother.of(first, -3, second, -3)));
		Stock leftFirst = stored(first);
		Stock leftSecond = stored(second);
		UUID commandId = UUID.randomUUID();

		// When a command cancels it
		ProducerRecord<String, String> command = CancelStockReservationMessageMother.of(commandId,
				confirmed.id().value());
		sendAndAwait(command);

		// Then its units are in the stocks again, and the one that it did not reserve is still reserved
		assertStoredAsAdjusted(leftFirst, 5, stored(first));
		assertStoredAsAdjusted(leftSecond, 3, stored(second));

		// And the adjustment is stored as cancelled, and published
		Adjustment cancelled = stored(confirmed);
		assertStoredAsCancelled(confirmed, cancelled);
		assertPublishedAsCancelled(cancelled, Map.of(first.id(), -3, second.id(), -3), published(confirmed));

		// And its issuer is told that it succeeded
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@Test
	void rejectsAConfirmedEntryWhoseUnitsAreNoLongerAvailable() {
		// Given an adjustment of 4 units that entered a stock, which has only 1 available since then
		Stock stock = storedStock(0, 0);
		Adjustment entry = storedAdjustment(StockChangesMother.of(stock, 4));
		storedAdjustment(StockChangesMother.of(stock, -3));

		// When a command cancels it
		// Then it is rejected, and nothing changes
		assertRejectedWithoutChanges(entry, stock, "stock.insufficient",
				"stock of product " + stock.id() + " has 1 units, so it cannot be changed by -4");
	}

	@Test
	void rejectsAConfirmedReservationWhoseUnitsNoLongerFitInTheStock() {
		// Given a confirmed reservation of 2 units, of a stock that was filled since then
		Stock stock = storedStock(2, 0);
		Adjustment confirmed = storedAsConfirmed(storedReservation(StockChangesMother.of(stock, -2)));
		storedAdjustment(StockChangesMother.of(stock, Quantity.MAXIMUM));

		// When a command cancels it
		// Then it is rejected, and nothing changes
		assertRejectedWithoutChanges(confirmed, stock, "stock.quantity-limit-exceeded",
				"stock of product " + stock.id() + " has 2147483647 units, so it cannot be changed by 2: "
						+ "the maximum is 2147483647");
	}

	@Test
	void rejectsAReservationThatDoesNotExist() {
		// Given the id of an adjustment that is not stored
		UUID unknown = AdjustmentIdMother.validValue();
		UUID commandId = UUID.randomUUID();

		// When a command cancels it
		ProducerRecord<String, String> command = CancelStockReservationMessageMother.of(commandId, unknown);
		sendAndAwait(command);

		// Then its issuer is told that it was rejected, and it is not a failure
		assertRepliedAsRejected(command, "adjustment.not-found", "adjustment " + unknown + " does not exist",
				outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();
		assertNothingPublished(List.of(), outboxEventReader.findByAggregateId(unknown));
	}

	@ParameterizedTest
	@MethodSource("invalidAdjustmentIds")
	void sendsToTheDeadLetterQueueACommandWithAnInvalidAdjustmentId(UUID adjustmentId, String expectedReason) {
		// Given a command with a missing or invalid adjustment id
		UUID commandId = UUID.randomUUID();
		ProducerRecord<String, String> command = CancelStockReservationMessageMother.of(commandId, adjustmentId);

		// When it is received
		sendAndAwait(command);

		// Then it is sent to the dead letter queue as it was received, with the reason, and its issuer gets no reply
		assertDeadLetter(command, expectedReason, deadLettersOf(command));
		assertThat(outboxReplyReader.findByCommandId(commandId)).isEmpty();
	}

	static Stream<Arguments> invalidAdjustmentIds() {
		UUID nonVersion4 = AdjustmentIdMother.nonVersion4Value();
		return Stream.of(
				arguments(named("no adjustment id", null), "adjustmentId must not be null"),
				arguments(named("an adjustment id not of version 4", nonVersion4),
						"adjustmentId must be a version 4 UUID, but was version 3: " + nonVersion4));
	}

	/** Stores a new stock with those units, some of them reserved, and reads it back, as it is stored. */
	private Stock storedStock(int quantity, int reserved) {
		Stock stock = StockMother.withUnits(StockMother.random(), quantity, reserved);
		stockRepository.save(StockMother.withVersion(stock, null));
		return stored(stock);
	}

	/** Stores a new pending adjustment that reserves the units of those changes in their stocks. */
	private Adjustment storedReservation(StockChanges changes) {
		return transaction.execute(status -> adjustmentRepository.save(Adjustment.reserve(AdjustmentIdMother.random(),
				changes, stockQueryRepository.findByIdsForUpdate(changes.productIds()), InstantMother.fixedClock())
				.value()));
	}

	/** Stores a new confirmed adjustment that makes those changes in their stocks. */
	private Adjustment storedAdjustment(StockChanges changes) {
		return transaction.execute(status -> adjustmentRepository.save(Adjustment.adjust(AdjustmentIdMother.random(),
				changes, stockQueryRepository.findByIdsForUpdate(changes.productIds()), InstantMother.fixedClock())
				.value()));
	}

	private Adjustment storedAsCancelled(Adjustment reservation) {
		return transaction.execute(status -> adjustmentRepository
				.save(locked(reservation).cancel(InstantMother.fixedClock()).value()));
	}

	private Adjustment storedAsConfirmed(Adjustment reservation) {
		return transaction.execute(status -> adjustmentRepository
				.save(locked(reservation).confirm(InstantMother.fixedClock()).value()));
	}

	private Adjustment locked(Adjustment adjustment) {
		return adjustmentQueryRepository.findByIdForUpdate(adjustment.id()).orElseThrow();
	}

	private Adjustment stored(Adjustment adjustment) {
		return adjustmentQueryRepository.findById(adjustment.id()).orElseThrow();
	}

	private Stock stored(Stock stock) {
		return stockQueryRepository.findById(stock.id()).orElseThrow();
	}

	private List<OutboxEventEntity> published(Adjustment adjustment) {
		return outboxEventReader.findByAggregateId(adjustment.id().value());
	}

	/** A command that cancels the adjustment is answered with the rejection, is not a failure and changes nothing. */
	private void assertRejectedWithoutChanges(Adjustment adjustment, Stock stock, String expectedCode,
			String expectedMessage) {
		Adjustment storedAdjustment = stored(adjustment);
		Stock storedStock = stored(stock);
		UUID commandId = UUID.randomUUID();
		ProducerRecord<String, String> command = CancelStockReservationMessageMother.of(commandId,
				adjustment.id().value());

		sendAndAwait(command);

		assertRepliedAsRejected(command, expectedCode, expectedMessage, outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();
		assertUnchanged(storedAdjustment, storedStock, List.of());
	}

	/** The adjustment and its stock are as they were, and no other event of the adjustment was published. */
	private void assertUnchanged(Adjustment adjustment, Stock stock, List<OutboxEventEntity> published) {
		assertStoredAs(adjustment, adjustment.version().value(), stored(adjustment));
		assertSameState(stock, stored(stock));
		assertNothingPublished(published, published(adjustment));
	}

}
