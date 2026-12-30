package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.Map;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlCriteriaTranslator;

/**
 * Translates the searches of stocks to HQL over {@link StockEntity}, whose attributes have the names of
 * the searchable fields of a stock, except the id of the product, which is the id of the entity,
 * and the quantity, which is the units available.
 */
final class StockHqlCriteriaTranslator extends HqlCriteriaTranslator {

	StockHqlCriteriaTranslator() {
		super("StockEntity", "s", Map.of("productId", "id", "quantity", "available"));
	}

}
