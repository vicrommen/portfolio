package com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.create;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.create.CreateProductRequest;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

/**
 * Creates {@link CreateProductRequest} instances for tests: valid requests, and copies of a request with
 * one value changed, for the scenarios that reject it.
 */
public final class CreateProductRequestMother {

	private CreateProductRequestMother() {
	}

	public static CreateProductRequest random() {
		return from(ProductNameMother.random(), DescriptionMother.random(), PriceMother.random());
	}

	/** The request that creates a product with the given data, as a client sends it. */
	public static CreateProductRequest from(ProductName name, Description description, Price price) {
		return new CreateProductRequest(name.value(), description.value(),
				new MoneyRequest(price.amount(), price.currency()));
	}

	public static CreateProductRequest withName(CreateProductRequest request, String name) {
		return new CreateProductRequest(name, request.description(), request.price());
	}

	public static CreateProductRequest withDescription(CreateProductRequest request, String description) {
		return new CreateProductRequest(request.name(), description, request.price());
	}

	public static CreateProductRequest withoutPrice(CreateProductRequest request) {
		return new CreateProductRequest(request.name(), request.description(), null);
	}

	/** The request with the amount of its price changed, in the same currency. */
	public static CreateProductRequest withAmount(CreateProductRequest request, BigDecimal amount) {
		return new CreateProductRequest(request.name(), request.description(),
				new MoneyRequest(amount, request.price().currency()));
	}

	/** The request with the currency of its price changed, for the same amount. */
	public static CreateProductRequest withCurrency(CreateProductRequest request, Currency currency) {
		return new CreateProductRequest(request.name(), request.description(),
				new MoneyRequest(request.price().amount(), currency));
	}

}
