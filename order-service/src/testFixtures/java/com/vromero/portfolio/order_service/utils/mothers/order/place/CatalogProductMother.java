package com.vromero.portfolio.order_service.utils.mothers.order.place;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.order_service.utils.mothers.order.ProductIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.ProductNameMother;

/**
 * Creates {@link CatalogProduct} instances for tests.
 */
public final class CatalogProductMother {

	private CatalogProductMother() {
	}

	/** A product with a price in euros. */
	public static CatalogProduct random() {
		return new CatalogProduct(ProductIdMother.random(), ProductNameMother.random(), PriceMother.random());
	}

	/** The product of the given line, with its name and price. */
	public static CatalogProduct from(OrderLine line) {
		return new CatalogProduct(line.productId(), line.productName(), line.unitPrice());
	}

	/** A product with a price in yen, a currency without decimals. */
	public static CatalogProduct inYen() {
		return new CatalogProduct(ProductIdMother.random(), ProductNameMother.random(), PriceMother.inYen("5000"));
	}

}
