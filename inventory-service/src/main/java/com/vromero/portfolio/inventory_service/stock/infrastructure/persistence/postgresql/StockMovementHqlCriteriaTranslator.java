package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.Map;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlCriteriaTranslator;

/**
 * Translates the searches of movements to HQL over {@link StockMovementEntity}, whose attributes have
 * the names of the searchable fields of a movement. Its product, which every search is restricted to, is
 * part of its key.
 */
final class StockMovementHqlCriteriaTranslator extends HqlCriteriaTranslator {

	StockMovementHqlCriteriaTranslator() {
		super("StockMovementEntity", "m", Map.of("productId", "id.productId"));
	}

}
