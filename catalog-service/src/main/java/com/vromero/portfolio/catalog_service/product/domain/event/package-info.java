/**
 * Domain events of the product aggregate.
 * <p>
 * Contains the sealed {@code ProductEvent} interface and one record per business fact. Only the
 * {@code Product} aggregate creates them, through their {@code of(Product)} factories: the factories
 * are public because the events live in another package, and an architecture rule enforces that no
 * other class calls them (ADR-0030).
 */
package com.vromero.portfolio.catalog_service.product.domain.event;
