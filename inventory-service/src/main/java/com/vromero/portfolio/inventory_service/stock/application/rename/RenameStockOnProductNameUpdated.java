package com.vromero.portfolio.inventory_service.stock.application.rename;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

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
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.shared_kernel.application.inbox.Inbox;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageType;
import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: the stock of a product is renamed when an event tells that the name of the product was updated.
 * <p>
 * The event is registered in the inbox in the same transaction, so each one is processed only once: a
 * repeated one is rejected, and changes nothing (ADR-0111).
 * <p>
 * Stores the stock and publishes its {@code StockRenamed} event through the outbox, only if the name is
 * another one.
 * <p>
 * Logs each stock renamed, with the id of its product, and at {@code DEBUG} each one that already had the
 * name. A rejected change is not logged here.
 */
@Service
public class RenameStockOnProductNameUpdated {

	private static final Logger log = LoggerFactory.getLogger(RenameStockOnProductNameUpdated.class);

	private static final String PRODUCT_ID = "productId";

	private final Inbox inbox;
	private final StockQueryRepository stockQueryRepository;
	private final StockRepository stockRepository;
	private final OutboxPublisher outboxPublisher;
	private final Clock clock;

	public RenameStockOnProductNameUpdated(Inbox inbox, StockQueryRepository stockQueryRepository,
			StockRepository stockRepository, OutboxPublisher outboxPublisher, Clock clock) {
		this.inbox = inbox;
		this.stockQueryRepository = stockQueryRepository;
		this.stockRepository = stockRepository;
		this.outboxPublisher = outboxPublisher;
		this.clock = clock;
	}

	/**
	 * Renames and stores the stock of the product because of the event with the given id.
	 *
	 * @return the stock as stored, with its new version, or unchanged if it already had the name
	 * @throws com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException if the
	 * event was already processed
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the id or the name is
	 * missing or invalid
	 * @throws StockNotFoundException if the product has no stock
	 */
	@Transactional
	public Stock rename(UUID eventId, UUID productId, String productName) {
		inbox.register(eventId, MessageType.EVENT);
		ProductId id = Validations.requireNonNull(ValueUtils.of(PRODUCT_ID, ProductId.of(productId)));
		ProductName name = ProductName.of(productName);
		Stock stock = stockQueryRepository.findById(id).orElseThrow(() -> new StockNotFoundException(List.of(id)));

		Result<Stock, StockEvent> result = stock.rename(name, clock);
		if (!result.changed()) {
			log.debug("Stock of product {} unchanged: it already had the name, in version {}", id, stock.version());
			return result.value();
		}

		Stock saved = stockRepository.save(result.value());
		result.event().ifPresent(outboxPublisher::publish);
		log.info("Stock of product {} renamed, in version {}", id, saved.version());
		return saved;
	}

}
