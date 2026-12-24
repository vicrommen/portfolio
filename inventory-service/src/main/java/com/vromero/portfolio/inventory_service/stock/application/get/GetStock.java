package com.vromero.portfolio.inventory_service.stock.application.get;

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

/**
 * Use case: get the stock of a product, without locking it (inventory ADR-0006).
 * <p>
 * Logs each stock read at {@code DEBUG}: a read changes nothing, so it is only of interest when looking
 * into a problem. A product without a stock is not logged here: the API logs every error it answers
 * (ADR-0064).
 */
@Service
public class GetStock {

	private static final Logger log = LoggerFactory.getLogger(GetStock.class);

	private final StockQueryRepository stockQueryRepository;

	public GetStock(StockQueryRepository stockQueryRepository) {
		this.stockQueryRepository = stockQueryRepository;
	}

	/**
	 * The stock of the product, whose id is never {@code null}, with its stored version.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the id is invalid
	 * @throws StockNotFoundException if the product has no stock
	 */
	@Transactional(readOnly = true)
	public Stock get(UUID productId) {
		ProductId id = ProductId.of(productId);
		Stock stock = stockQueryRepository.findById(id).orElseThrow(() -> new StockNotFoundException(List.of(id)));
		log.debug("Stock of product {} read with {} units, in version {}", id, stock.quantity(), stock.version());
		return stock;
	}

}
