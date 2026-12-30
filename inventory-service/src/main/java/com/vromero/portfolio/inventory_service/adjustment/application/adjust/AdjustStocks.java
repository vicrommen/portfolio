package com.vromero.portfolio.inventory_service.adjustment.application.adjust;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentQueryRepository;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentRepository;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.change.StockChanges;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: the stocks of several products are adjusted at once, all of them or none, without waiting for any
 * confirmation.
 * <p>
 * Loads the stocks locked, so that simultaneous operations on the same products wait for each other (inventory
 * ADR-0006), and stores a confirmed {@link Adjustment}, which stores their units too. Publishes its
 * {@code AdjustmentApplied} event through the outbox. If the change of any product is rejected, nothing is
 * stored. A repeated operation, recognized by its id, changes nothing.
 */
// Named apart from the use case of the stock domain with the same name, while both exist.
@Service("adjustStocksByAdjustment")
public class AdjustStocks {

	private static final Logger log = LoggerFactory.getLogger(AdjustStocks.class);

	/** Longest duration of an adjustment, which includes the wait for the locked stocks (inventory ADR-0006). */
	private static final int TIMEOUT_SECONDS = 2;

	private static final String ADJUSTMENT_ID = "adjustmentId";

	private final StockQueryRepository stockQueryRepository;
	private final AdjustmentQueryRepository adjustmentQueryRepository;
	private final AdjustmentRepository adjustmentRepository;
	private final EventPublisher eventPublisher;
	private final Clock clock;

	public AdjustStocks(StockQueryRepository stockQueryRepository,
			AdjustmentQueryRepository adjustmentQueryRepository, AdjustmentRepository adjustmentRepository,
			EventPublisher eventPublisher, Clock clock) {
		this.stockQueryRepository = stockQueryRepository;
		this.adjustmentQueryRepository = adjustmentQueryRepository;
		this.adjustmentRepository = adjustmentRepository;
		this.eventPublisher = eventPublisher;
		this.clock = clock;
	}

	/**
	 * Adjusts the stock of each product by its change: positive when units enter, negative when they leave.
	 *
	 * @param adjustmentId the id of the new adjustment, chosen by the caller to repeat the operation safely
	 * @param changesByProduct the change of each product, by the id of the product
	 * @return the confirmed adjustment as stored, the one of the first time if the operation is repeated
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if an id or a change is missing
	 * or invalid, or there are no changes
	 * @throws com.vromero.portfolio.inventory_service.adjustment.domain.ConflictingAdjustmentException if the
	 * id was already used with other products or units
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.StockNotFoundException if any product has no
	 * stock
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.InsufficientStockException if more units of a
	 * product leave than the available ones
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.StockQuantityLimitExceededException if more
	 * units of a product enter than its stock can hold
	 */
	@Transactional(timeout = TIMEOUT_SECONDS)
	public Adjustment adjust(UUID adjustmentId, Map<UUID, Integer> changesByProduct) {
		AdjustmentId id = requireNonNull(ValueUtils.of(ADJUSTMENT_ID, AdjustmentId.of(adjustmentId)));
		StockChanges changes = StockChanges.of(changesByProduct);

		List<Stock> stocks = stockQueryRepository.findByIdsForUpdate(changes.productIds());
		// Searched once the stocks are locked, so that a simultaneous repetition finds the first one.
		Optional<Adjustment> applied = adjustmentQueryRepository.findById(id);
		if (applied.isPresent()) {
			applied.get().validateSameChanges(changes);
			log.debug("Stocks unchanged: adjustment {} was already applied to them", id);
			return applied.get();
		}

		Result<Adjustment, AdjustmentEvent> result = Adjustment.adjust(id, changes, stocks, clock);
		Adjustment saved = adjustmentRepository.save(result.value());
		result.event().ifPresent(eventPublisher::publish);

		log.info("Stocks of {} products adjusted by adjustment {}, in version {}", stocks.size(), id,
				saved.version());
		return saved;
	}

}
