package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlCriteriaTranslator;

/**
 * Translates the searches of products to HQL over {@link ProductEntity}, whose attributes have the
 * names of the searchable fields of a product.
 */
final class ProductHqlCriteriaTranslator extends HqlCriteriaTranslator {

	ProductHqlCriteriaTranslator() {
		super("ProductEntity", "p");
	}

}
