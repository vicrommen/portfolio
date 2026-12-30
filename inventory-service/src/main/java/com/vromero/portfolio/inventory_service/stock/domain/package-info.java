/**
 * Domain layer of the stock domain.
 * <p>
 * Contains the business model and rules: aggregates, entities, value objects, domain events and the
 * ports (interfaces) the domain needs from the outside world, such as repositories. It does not
 * depend on the application or infrastructure layers, nor on any framework.
 * <p>
 * This package holds only the aggregate root, the identifiers it holds, its ports and the
 * exceptions of the rules that span several of its parts. The parts of the aggregate live in one
 * subpackage per business concept ({@code change}, {@code movement}, {@code product}, {@code quantity} and
 * {@code timestamp}), and its domain events in {@code event} (ADR-0015).
 */
package com.vromero.portfolio.inventory_service.stock.domain;
