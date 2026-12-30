package com.vromero.portfolio.inventory_service.stock.application.reserve;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.domain.change.StockChanges;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementRepository;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.application.inbox.Inbox;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageType;
import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: the units of the products of an order are reserved in their stocks, all of them or none, when a
 * command asks for it.
 * <p>
 * The command is registered in the inbox in the same transaction, so each one is processed only once: a
 * repeated one is rejected, and changes nothing (ADR-0111).
 * <p>
 * Loads the stocks locked, so that simultaneous operations on the same products wait for each other
 * (inventory ADR-0006), reserves the units of each one by a pending movement, and then stores all the stocks
 * and movements at once and publishes their {@code StockReserved} events through the outbox. If any
 * reservation is rejected, nothing is stored.
 * <p>
 * Logs each stock with reserved units, with the ids of its product and its movement. A rejected reservation
 * is not logged here.
 */
@Service
public class ReserveStock {

	private static final Logger log = LoggerFactory.getLogger(ReserveStock.class);

	/** Longest duration of a reservation, which includes the wait for the locked stocks (inventory ADR-0006). */
	private static final int TIMEOUT_SECONDS = 2;

	private static final String ORDER_ID = "orderId";

	private final Inbox inbox;
	private final StockQueryRepository stockQueryRepository;
	private final StockRepository stockRepository;
	private final StockMovementRepository stockMovementRepository;
	private final EventPublisher eventPublisher;
	private final Clock clock;

	public ReserveStock(Inbox inbox, StockQueryRepository stockQueryRepository, StockRepository stockRepository,
			StockMovementRepository stockMovementRepository, EventPublisher eventPublisher, Clock clock) {
		this.inbox = inbox;
		this.stockQueryRepository = stockQueryRepository;
		this.stockRepository = stockRepository;
		this.stockMovementRepository = stockMovementRepository;
		this.eventPublisher = eventPublisher;
		this.clock = clock;
	}

	/**
	 * Reserves the units of each product for the order, because of the command with the given id. The movements
	 * of every product have the id of the order.
	 *
	 * @param units the units to reserve of each product, as positive numbers, by the id of the product
	 * @return the stocks as stored, with their new versions, sorted by the id of their product
	 * @throws com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException if the
	 * command was already processed
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if an id or some units are missing
	 * or invalid, or there are no products
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.movement.MovementNotAnExitException if some
	 * units are negative
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.StockNotFoundException if any product has no
	 * stock
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.InsufficientStockException if a stock has
	 * fewer units available than those to reserve
	 */
	@Transactional(timeout = TIMEOUT_SECONDS)
	public List<Stock> reserve(UUID commandId, UUID orderId, Map<UUID, Integer> units) {
		inbox.register(commandId, MessageType.COMMAND);
		StockMovementId id = Validations.requireNonNull(ValueUtils.of(ORDER_ID, StockMovementId.of(orderId)));
		StockChanges changes = StockChanges.exitsOf(units);

		List<Stock> stocks = stockQueryRepository.findByIdsForUpdate(changes.productIds());
		changes.validateEveryProductHasStock(stocks);

		List<Reservation> reservations = stocks.stream()
				.map(stock -> reserve(stock, id, changes.changeOf(stock)))
				.toList();
		List<Stock> saved = save(reservations);
		saved.forEach(stock -> log.info("Units of the stock of product {} reserved by {} in movement {}, in version {}",
				stock.id(), changes.changeOf(stock), id, stock.version()));
		return saved;
	}

	private Reservation reserve(Stock stock, StockMovementId movementId, QuantityChange change) {
		StockMovement movement = StockMovement.pending(movementId, stock.id(), change, clock);
		Result<Stock, StockEvent> result = stock.reserve(movement);
		return new Reservation(result.value(), movement, result.event().orElseThrow());
	}

	/** Stores the stocks and the movements of all the reservations, and publishes their events, at once. */
	private List<Stock> save(List<Reservation> reservations) {
		List<Stock> saved = stockRepository.saveAll(reservations.stream().map(Reservation::stock).toList());
		stockMovementRepository.saveAll(reservations.stream().map(Reservation::movement).toList());
		eventPublisher.publishAll(reservations.stream().map(Reservation::event).toList());
		return saved;
	}

	/** A stock with reserved units, not stored yet, with its pending movement and the event that records it. */
	private record Reservation(Stock stock, StockMovement movement, StockEvent event) {
	}

}
