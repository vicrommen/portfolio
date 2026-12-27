/**
 * Domain layer of the product domain.
 * <p>
 * Contains the business model and rules: aggregates, entities, value objects, domain events and the
 * ports (interfaces) the domain needs from the outside world, such as repositories. It does not
 * depend on the application or infrastructure layers, nor on any framework.
 * <p>
 * This package holds only the aggregate root, its identifier and its repositories. The parts of the
 * aggregate live in one subpackage per business concept ({@code detail}, {@code price}, {@code status} and
 * {@code timestamp}), and its domain events in {@code event} (ADR-0015).
 */
package com.vromero.portfolio.catalog_service.product.domain;
