package com.vromero.portfolio.inventory_service.adjustment;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAs;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAsConfirmed;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.AdjustmentOutboxEventAssertions.assertPublishedAsConfirmed;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.ConfirmStockReservationReplyAssertions.assertRepliedAsRejected;
import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.ConfirmStockReservationReplyAssertions.assertRepliedAsSucceeded;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertStoredAsConfirmed;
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
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.StockChangesMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.messaging.kafka.ConfirmStockReservationMessageMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Use case: another service confirms the units that it reserved with a command, {@code confirm-stock-reservation.v1}
 * (ADR-0051). Its request is the message, sent as its issuer does.
 * <p>
 * Every behaviour that can be observed: the units that leave the stocks, with the adjustment, its event and the
 * reply, the commands that change nothing, those that are rejected, and those that cannot be processed, sent to the
 * dead letter queue without a reply. The messages without a header or that cannot be read are tested in
 * {@link ReserveStockEndToEndTest}, since they are the same for every command (ADR-0118).
 */
class ConfirmStockReservationEndToEndTest extends AbstractEndToEndTest {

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
	void takesTheReservedUnitsFromTheirStocksAndRepliesThatItSucceeded() {
		// Given a reservation of some units of a stock, which has another one reserved, and of every unit of another
		Stock first = storedStock(5, 1);
		Stock second = storedStock(3, 0);
		Adjustment reservation = storedReservation(StockChangesMother.of(first, -3, second, -3));
		Stock reservedFirst = stored(first);
		Stock reservedSecond = stored(second);
		UUID commandId = UUID.randomUUID();

		// When a command confirms it
		ProducerRecord<String, String> command = ConfirmStockReservationMessageMother.of(commandId,
				reservation.id().value());
		sendAndAwait(command);

		// Then its units leave the stocks and are no longer reserved, unlike the one that it did not reserve
		assertStoredAsConfirmed(reservedFirst, 2, 1, stored(first));
		assertStoredAsConfirmed(reservedSecond, 0, 0, stored(second));

		// And the adjustment is stored as confirmed, and published
		Adjustment confirmed = stored(reservation);
		assertStoredAsConfirmed(reservation, confirmed);
		assertPublishedAsConfirmed(confirmed, Map.of(first.id(), -3, second.id(), -3), published(reservation));

		// And its issuer is told that it succeeded
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@Test
	void discardsACommandAlreadyProcessed() {
		// Given a command that confirmed a reservation
		Stock stock = storedStock(5, 0);
		Adjustment reservation = storedReservation(StockChangesMother.of(stock, -2));
		UUID commandId = UUID.randomUUID();
		ProducerRecord<String, String> command = ConfirmStockReservationMessageMother.of(commandId,
				reservation.id().value());
		sendAndAwait(command);
		Adjustment confirmed = stored(reservation);
		Stock left = stored(stock);
		List<OutboxEventEntity> published = published(reservation);

		// When it is received again
		sendAndAwait(command);

		// Then it is discarded: nothing changes, there is no second reply, and it is not a failure
		assertUnchanged(confirmed, left, published);
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();
	}

	@Test
	void changesNothingWhenItIsAlreadyConfirmedAndRepliesThatItSucceeded() {
		// Given a reservation already confirmed
		Stock stock = storedStock(5, 0);
		Adjustment confirmed = storedAsConfirmed(storedReservation(StockChangesMother.of(stock, -2)));
		Stock left = stored(stock);
		UUID commandId = UUID.randomUUID();

		// When another command confirms it
		ProducerRecord<String, String> command = ConfirmStockReservationMessageMother.of(commandId,
				confirmed.id().value());
		sendAndAwait(command);

		// Then nothing changes, and its issuer is told that it succeeded
		assertUnchanged(confirmed, left, List.of());
		assertRepliedAsSucceeded(command, outboxReplyReader.findByCommandId(commandId));
	}

	@Test
	void rejectsACancelledReservation() {
		// Given a cancelled reservation
		Stock stock = storedStock(5, 0);
		Adjustment cancelled = storedAsCancelled(storedReservation(StockChangesMother.of(stock, -2)));
		Stock released = stored(stock);
		UUID commandId = UUID.randomUUID();

		// When a command confirms it
		ProducerRecord<String, String> command = ConfirmStockReservationMessageMother.of(commandId,
				cancelled.id().value());
		sendAndAwait(command);

		// Then its issuer is told that it was rejected, and it is not a failure
		assertRepliedAsRejected(command, "adjustment.status-not-allowed",
				"adjustment must be in status PENDING, but was CANCELLED", outboxReplyReader.findByCommandId(commandId));
		assertThat(deadLettersOf(command)).isEmpty();

		// And nothing changes
		assertUnchanged(cancelled, released, List.of());
	}

	@Test
	void rejectsAReservationThatDoesNotExist() {
		// Given the id of an adjustment that is not stored
		UUID unknown = AdjustmentIdMother.validValue();
		UUID commandId = UUID.randomUUID();

		// When a command confirms it
		ProducerRecord<String, String> command = ConfirmStockReservationMessageMother.of(commandId, unknown);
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
		ProducerRecord<String, String> command = ConfirmStockReservationMessageMother.of(commandId, adjustmentId);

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

	private Adjustment storedAsConfirmed(Adjustment reservation) {
		return transaction.execute(status -> adjustmentRepository
				.save(locked(reservation).confirm(InstantMother.fixedClock()).value()));
	}

	private Adjustment storedAsCancelled(Adjustment reservation) {
		return transaction.execute(status -> adjustmentRepository
				.save(locked(reservation).cancel(InstantMother.fixedClock()).value()));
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

	/** The adjustment and its stock are as they were, and no other event of the adjustment was published. */
	private void assertUnchanged(Adjustment adjustment, Stock stock, List<OutboxEventEntity> published) {
		assertStoredAs(adjustment, adjustment.version().value(), stored(adjustment));
		assertSameState(stock, stored(stock));
		assertNothingPublished(published, published(adjustment));
	}

}
