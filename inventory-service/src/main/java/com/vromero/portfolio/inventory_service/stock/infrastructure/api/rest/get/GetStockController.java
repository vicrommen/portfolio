package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.get;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.inventory_service.stock.application.get.GetStock;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.StockResponse;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.StockResponseAssembler;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;

/**
 * Endpoint of the use case that gets the stock of a product: {@code GET /api/v1/stocks/{productId}}.
 * The stock is identified by its product (inventory ADR-0001).
 * <p>
 * Answers {@code 200 OK} with the stock and its ETag, or {@code 304 Not Modified} when
 * {@code If-None-Match} has the current ETag (ADR-0048).
 */
@RestController
public class GetStockController extends ApiV1Controller {

	private final GetStock getStock;

	public GetStockController(GetStock getStock) {
		this.getStock = getStock;
	}

	@GetMapping("/stocks/{productId}")
	public ResponseEntity<StockResponse> get(@PathVariable UUID productId) {
		Stock stock = getStock.get(productId);
		return ETaggedResponses.ok(stock.version(), StockResponseAssembler.toResponse(stock));
	}

}
