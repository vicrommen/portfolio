/**
 * Domain events of the order aggregate.
 * <p>
 * Contains the sealed {@code OrderEvent} interface and one record per business fact. Only the
 * {@code Order} aggregate creates them, through their {@code of(Order)} factories: the factories are
 * public because the events live in another package, and an architecture rule enforces that no other
 * class calls them (ADR-0030).
 */
package com.vromero.portfolio.order_service.order.domain.event;
