package com.vromero.portfolio.catalog_service.product.domain.status;

/**
 * Status of a product in the catalog. It is a closed set: a product cannot be in a status that is not
 * listed here.
 */
public enum ProductStatus {

	/** Part of the current catalog. */
	AVAILABLE,

	/** Withdrawn from the catalog, until it is enabled again. */
	DISCONTINUED

}
