package com.vromero.portfolio.inventory_service.stock.application.adjust;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockNotFoundException;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.movement.ConflictingMovementException;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementRepository;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * Use case: the stocks of several products are adjusted at once, all of them or none.
 * <p>
 * Loads the stocks locked, so that simultaneous adjustments of the same products wait for each other
 * (inventory ADR-0006), adjusts each one by a movement of its product, and stores the stock and the
 * movement and publishes its {@code StockAdjusted} event through the outbox, in one transaction. If any
 * adjustment is rejected, everything is rolled back. A repeated operation, recognized by its id, changes
 * nothing, so it is neither stored nor published.
 * <p>
 * Logs each stock adjusted, with the ids of its product and its movement, and at {@code DEBUG} each
 * repeated operation. A rejected adjustment is not logged here: the API logs every error it answers
 * (ADR-0064).
 */
@Service
public class AdjustStocks {

	private static final Logger log = LoggerFactory.getLogger(AdjustStocks.class);

	/**
	 * Longest duration of an adjustment, which includes the wait for the locked stocks (inventory
	 * ADR-0006). Each wait holds a connection, so without a limit a transaction that hangs would leave the
	 * service without them.
	 */
	private static final int TIMEOUT_SECONDS = 2;

	private static final String MOVEMENT_ID = "movementId";
	private static final String CHANGES = "changes";
	private static final String PRODUCT_ID = "productId";
	private static final String CHANGE = "change";

	private final StockQueryRepository stockQueryRepository;
	private final StockRepository stockRepository;
	private final StockMovementQueryRepository stockMovementQueryRepository;
	private final StockMovementRepository stockMovementRepository;
	private final OutboxPublisher outboxPublisher;
	private final Clock clock;

	public AdjustStocks(StockQueryRepository stockQueryRepository, StockRepository stockRepository,
			StockMovementQueryRepository stockMovementQueryRepository,
			StockMovementRepository stockMovementRepository, OutboxPublisher outboxPublisher, Clock clock) {
		this.stockQueryRepository = stockQueryRepository;
		this.stockRepository = stockRepository;
		this.stockMovementQueryRepository = stockMovementQueryRepository;
		this.stockMovementRepository = stockMovementRepository;
		this.outboxPublisher = outboxPublisher;
		this.clock = clock;
	}

	/**
	 * Adjusts the stock of each product by its change: positive when units enter, negative when they
	 * leave. The movements of every product share the given id, chosen by the client.
	 *
	 * @param changes the change of each product, by the id of the product
	 * @return the stocks as stored, with their new versions, or unchanged, as they are now, if the
	 * operation was already applied; sorted by the id of their product
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if an id or a change is
	 * missing or invalid, or there are no changes
	 * @throws StockNotFoundException if any product has no stock
	 * @throws ConflictingMovementException if the id was already used with other products or units
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.InsufficientStockException if
	 * more units of a product leave than its stock has
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.StockQuantityLimitExceededException if
	 * more units of a product enter than its stock can hold
	 */
	@Transactional(timeout = TIMEOUT_SECONDS)
	public List<Stock> adjust(UUID movementId, Map<UUID, Integer> changes) {
		StockMovementId id = Validations.requireNonNull(ValueUtils.of(MOVEMENT_ID, StockMovementId.of(movementId)));
		Map<ProductId, QuantityChange> changesByProduct = toChangesByProduct(changes);

		List<Stock> stocks = retrieveForUpdate(changesByProduct.keySet());
		if (isAlreadyApplied(id, changesByProduct)) {
			log.debug("Stocks unchanged: movement {} was already applied to them", id);
			return stocks;
		}

		return stocks.stream()
				.map(stock -> adjust(stock, id, changesByProduct.get(stock.id())))
				.toList();
	}

	/**
	 * The stocks of the products, locked until the transaction ends.
	 *
	 * @throws StockNotFoundException if any product has no stock
	 */
	private List<Stock> retrieveForUpdate(Set<ProductId> productIds) {
		List<Stock> stocks = stockQueryRepository.findByIdsForUpdate(productIds);
		validateEveryProductHasStock(productIds, stocks);
		return stocks;
	}

	/**
	 * Whether the operation is a repeated one. Asked once the stocks are locked, so that a simultaneous
	 * repetition finds the movements of the first one.
	 *
	 * @throws ConflictingMovementException if the id was already used with other products or units
	 */
	private boolean isAlreadyApplied(StockMovementId id, Map<ProductId, QuantityChange> changesByProduct) {
		Map<ProductId, QuantityChange> applied = stockMovementQueryRepository
				.findByIds(changesByProduct.keySet(), id).stream()
				.collect(Collectors.toMap(StockMovement::productId, StockMovement::change));

		if (!applied.isEmpty() && !applied.equals(changesByProduct)) {
			throw new ConflictingMovementException(id);
		}
		return !applied.isEmpty();
	}

	private Stock adjust(Stock stock, StockMovementId movementId, QuantityChange change) {
		StockMovement movement = StockMovement.of(movementId, stock.id(), change, clock);
		Result<Stock, StockEvent> result = stock.adjust(movement);

		Stock saved = stockRepository.save(result.value());
		stockMovementRepository.save(movement);
		result.event().ifPresent(outboxPublisher::publish);
		log.info("Stock of product {} adjusted by {} in movement {}, in version {}", saved.id(), movement.change(),
				movement.id(), saved.version());
		return saved;
	}

	/**
	 * The change of each product as value objects.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if there are no changes, or a
	 * product or its change is missing or invalid
	 */
	private static Map<ProductId, QuantityChange> toChangesByProduct(Map<UUID, Integer> changes) {
		Validations.requireNonNull(ValueUtils.of(CHANGES, changes));
		Lists.requireNotEmpty(ValueUtils.of(CHANGES, new ArrayList<>(changes.keySet())));

		Map<ProductId, QuantityChange> changesByProduct = new LinkedHashMap<>();
		changes.forEach((productId, change) -> changesByProduct.put(
				Validations.requireNonNull(ValueUtils.of(PRODUCT_ID, ProductId.of(productId))),
				Validations.requireNonNull(ValueUtils.of(CHANGE, QuantityChange.of(change)))));
		return changesByProduct;
	}

	/**
	 * @throws StockNotFoundException with the products whose stock was not found, if there are any
	 */
	private static void validateEveryProductHasStock(Set<ProductId> productIds, List<Stock> stocks) {
		if (stocks.size() != productIds.size()) {
			Set<ProductId> missing = new LinkedHashSet<>(productIds);
			stocks.forEach(stock -> missing.remove(stock.id()));
			throw new StockNotFoundException(missing);
		}
	}

}
