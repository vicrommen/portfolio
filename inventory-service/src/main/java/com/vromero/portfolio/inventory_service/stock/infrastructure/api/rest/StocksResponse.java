package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest;

import java.util.List;

/**
 * Several stocks, as answered by the API. They have no {@code ETag}: each one has its own version
 * (ADR-0048).
 */
public record StocksResponse(List<StockResponse> stocks) {
}
