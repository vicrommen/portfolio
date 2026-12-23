/**
 * Domain events of the stock aggregate.
 * <p>
 * Contains the sealed {@code StockEvent} interface and one record per business fact. Only the
 * {@code Stock} aggregate creates them, through their {@code of(Stock)} factories: the factories are
 * public because the events live in another package, and an architecture rule enforces that no other
 * class calls them (ADR-0030).
 */
package com.vromero.portfolio.inventory_service.stock.domain.event;
