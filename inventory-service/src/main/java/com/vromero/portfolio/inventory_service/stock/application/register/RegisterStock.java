package com.vromero.portfolio.inventory_service.stock.application.register;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: the stock of a product is registered, without units.
 * <p>
 * If the product has no stock yet, stores it and publishes its {@code StockRegistered} event through the
 * outbox, in one transaction. If it already has one, that stock is registered again, which changes
 * nothing, so nothing is published. The repository decides which case it is while it stores the stock,
 * so of two simultaneous registrations one stores it and the other one finds it.
 * <p>
 * Logs each stock registered, with the id of its product, and at {@code DEBUG} each repeated
 * registration. A rejected registration is not logged here: the API logs every error it answers
 * (ADR-0064).
 */
@Service
public class RegisterStock {

	private static final Logger log = LoggerFactory.getLogger(RegisterStock.class);

	private final StockQueryRepository stockQueryRepository;
	private final StockRepository stockRepository;
	private final OutboxPublisher outboxPublisher;
	private final Clock clock;

	public RegisterStock(StockQueryRepository stockQueryRepository, StockRepository stockRepository,
			OutboxPublisher outboxPublisher, Clock clock) {
		this.stockQueryRepository = stockQueryRepository;
		this.stockRepository = stockRepository;
		this.outboxPublisher = outboxPublisher;
		this.clock = clock;
	}

	/**
	 * Registers and stores the stock of the product, whose id is never {@code null}.
	 *
	 * @return the new stock as stored, with its version, or the stock the product already had, unchanged,
	 * if it was registered with the same name
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the id is
	 * invalid, or the name is missing or invalid
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.StockAlreadyRegisteredException if the
	 * product already has a stock registered with another name
	 */
	@Transactional
	public Stock register(UUID productId, String productName) {
		ProductId id = ProductId.of(productId);
		ProductName name = ProductName.of(productName);

		Result<Stock, StockEvent> result = Stock.register(id, name, clock);
		Optional<Stock> saved = stockRepository.saveIfAbsent(result.value());
		if (saved.isEmpty()) {
			return registerAgain(id, name);
		}

		result.event().ifPresent(outboxPublisher::publish);
		log.info("Stock of product {} registered, in version {}", id, saved.get().version());
		return saved.get();
	}

	/** The stock that the product already has, unchanged. */
	private Stock registerAgain(ProductId id, ProductName name) {
		Stock registered = stockQueryRepository.findById(id).orElseThrow();
		Stock unchanged = registered.registerAgain(name).value();
		log.debug("Stock of product {} unchanged: it was already registered, in version {}", id, unchanged.version());
		return unchanged;
	}

}
