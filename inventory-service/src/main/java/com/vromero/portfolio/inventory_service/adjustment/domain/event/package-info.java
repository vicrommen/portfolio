/**
 * Domain events of the adjustment aggregate.
 * <p>
 * Contains the sealed {@code AdjustmentEvent} interface and one record per business fact. Only the
 * {@code Adjustment} aggregate creates them, through their {@code of(Adjustment)} factories (ADR-0030).
 */
package com.vromero.portfolio.inventory_service.adjustment.domain.event;
