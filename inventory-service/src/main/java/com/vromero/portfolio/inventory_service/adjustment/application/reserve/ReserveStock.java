package com.vromero.portfolio.inventory_service.adjustment.application.reserve;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentRepository;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: units of several products are reserved in their stocks, all of them or none.
 * <p>
 * Loads the stocks locked, so that simultaneous operations on the same products wait for each other (inventory
 * ADR-0006), and stores a pending {@link Adjustment}, which stores their units too. Publishes its
 * {@code AdjustmentReserved} event through the outbox. If the units of any product
 * cannot be reserved, nothing is stored.
 */
@Service
public class ReserveStock {

	private static final Logger log = LoggerFactory.getLogger(ReserveStock.class);

	private static final String ADJUSTMENT_ID = "adjustmentId";

	private final StockQueryRepository stockQueryRepository;
	private final AdjustmentRepository adjustmentRepository;
	private final EventPublisher eventPublisher;
	private final Clock clock;

	public ReserveStock(StockQueryRepository stockQueryRepository,
			AdjustmentRepository adjustmentRepository, EventPublisher eventPublisher, Clock clock) {
		this.stockQueryRepository = stockQueryRepository;
		this.adjustmentRepository = adjustmentRepository;
		this.eventPublisher = eventPublisher;
		this.clock = clock;
	}

	/**
	 * Reserves the units of each product.
	 *
	 * @param adjustmentId the id of the new adjustment, chosen by the caller to confirm or cancel it later
	 * @param unitsByProduct the units to reserve of each product, as positive numbers, by the id of the product
	 * @return the pending adjustment as stored, with its version and the stocks with their new units
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if an id or some units are missing
	 * or invalid, or there are no products
	 * @throws com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentNotAnExitException if some
	 * units are negative
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.StockNotFoundException if any product has no
	 * stock
	 * @throws com.vromero.portfolio.inventory_service.adjustment.domain.InsufficientStockException if a stock has
	 * fewer units available than those to reserve
	 */
	@Transactional
	public Adjustment reserve(UUID adjustmentId, Map<UUID, Integer> unitsByProduct) {
		AdjustmentId id = requireNonNull(ValueUtils.of(ADJUSTMENT_ID, AdjustmentId.of(adjustmentId)));
		StockChanges changes = StockChanges.exitsOf(unitsByProduct);

		List<Stock> stocks = stockQueryRepository.findByIdsForUpdate(changes.productIds());
		Result<Adjustment, AdjustmentEvent> result = Adjustment.reserve(id, changes, stocks, clock);

		Adjustment saved = adjustmentRepository.save(result.value());
		result.event().ifPresent(eventPublisher::publish);

		log.info("Units of {} products reserved by adjustment {}, in version {}", stocks.size(), id, saved.version());
		return saved;
	}

}
