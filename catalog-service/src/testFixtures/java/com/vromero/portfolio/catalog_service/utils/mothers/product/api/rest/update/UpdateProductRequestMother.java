package com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.update;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.update.UpdateProductRequest;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

/**
 * Creates {@link UpdateProductRequest} instances for tests: requests that change all the data of a
 * product, a single part of it, or nothing.
 */
public final class UpdateProductRequestMother {

	private UpdateProductRequestMother() {
	}

	/** Changes all the data of the product to other than that of a random one. */
	public static UpdateProductRequest other() {
		return from(ProductNameMother.other(), DescriptionMother.other(), PriceMother.other());
	}

	/** The request that updates a product with all the given data, as a client sends it. */
	public static UpdateProductRequest from(ProductName name, Description description, Price price) {
		return new UpdateProductRequest(name.value(), description.value(),
				new MoneyRequest(price.amount(), price.currency()));
	}

	/** A request that changes nothing: every member was left out. */
	public static UpdateProductRequest empty() {
		return new UpdateProductRequest(null, null, null);
	}

	public static UpdateProductRequest onlyName(String name) {
		return new UpdateProductRequest(name, null, null);
	}

	public static UpdateProductRequest onlyDescription(String description) {
		return new UpdateProductRequest(null, description, null);
	}

	public static UpdateProductRequest onlyAmount(BigDecimal amount) {
		return new UpdateProductRequest(null, null, new MoneyRequest(amount, null));
	}

	public static UpdateProductRequest onlyCurrency(Currency currency) {
		return new UpdateProductRequest(null, null, new MoneyRequest(null, currency));
	}

}
