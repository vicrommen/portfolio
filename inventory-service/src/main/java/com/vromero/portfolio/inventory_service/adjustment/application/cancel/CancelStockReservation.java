package com.vromero.portfolio.inventory_service.adjustment.application.cancel;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentNotFoundException;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentQueryRepository;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentRepository;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: the units reserved by an adjustment are available again in their stocks, those of all its products,
 * also if the reservation was already confirmed and they had left.
 * <p>
 * Loads the adjustment and its stocks locked, so that simultaneous operations on any of them wait for each other
 * (inventory ADR-0006). Only if the adjustment changed, stores it, which stores the units of its stocks too, and
 * publishes its {@code AdjustmentCancelled} event through the outbox.
 */
@Service
public class CancelStockReservation {

	private static final Logger log = LoggerFactory.getLogger(CancelStockReservation.class);

	private static final String ADJUSTMENT_ID = "adjustmentId";

	private final AdjustmentQueryRepository adjustmentQueryRepository;
	private final AdjustmentRepository adjustmentRepository;
	private final EventPublisher eventPublisher;
	private final Clock clock;

	public CancelStockReservation(AdjustmentQueryRepository adjustmentQueryRepository,
			AdjustmentRepository adjustmentRepository, EventPublisher eventPublisher, Clock clock) {
		this.adjustmentQueryRepository = adjustmentQueryRepository;
		this.adjustmentRepository = adjustmentRepository;
		this.eventPublisher = eventPublisher;
		this.clock = clock;
	}

	/**
	 * Cancels the adjustment that reserved the units.
	 *
	 * @param adjustmentId the id that the caller chose to reserve them
	 * @return the cancelled adjustment as stored, with its new version, or unchanged, with its current version, if
	 * it was already cancelled
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the id is missing or invalid
	 * @throws AdjustmentNotFoundException if the adjustment does not exist
	 * @throws com.vromero.portfolio.inventory_service.adjustment.domain.InsufficientStockException if the adjustment
	 * is confirmed, and more units of a product entered than the available ones
	 * @throws com.vromero.portfolio.inventory_service.adjustment.domain.StockQuantityLimitExceededException if the
	 * adjustment is confirmed, and more units of a product left than its stock can hold again
	 */
	@Transactional
	public Adjustment cancel(UUID adjustmentId) {
		AdjustmentId id = requireNonNull(ValueUtils.of(ADJUSTMENT_ID, AdjustmentId.of(adjustmentId)));
		Adjustment adjustment = adjustmentQueryRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new AdjustmentNotFoundException(id));

		Result<Adjustment, AdjustmentEvent> result = adjustment.cancel(clock);

		if (!result.changed()) {
			log.debug("Adjustment {} unchanged: already cancelled, in version {}", id, adjustment.version());
			return result.value();
		}
		Adjustment saved = adjustmentRepository.save(result.value());
		result.event().ifPresent(eventPublisher::publish);
		log.info("Adjustment {} cancelled, in version {}", id, saved.version());
		return saved;
	}

}
