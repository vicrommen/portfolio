package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlCriteriaTranslator;

/**
 * Translates the searches of orders to HQL over {@link OrderEntity}, whose attributes have the names
 * of the searchable fields of an order.
 */
final class OrderHqlCriteriaTranslator extends HqlCriteriaTranslator {

	OrderHqlCriteriaTranslator() {
		super("OrderEntity", "o");
	}

}
