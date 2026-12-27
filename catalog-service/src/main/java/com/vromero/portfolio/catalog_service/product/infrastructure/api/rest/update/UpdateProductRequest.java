package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.update;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Optional;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

/**
 * Body of the request that updates a product. Every member can be left out, also the amount or the
 * currency of the price, and keeps its current value: a member sent as {@code null} is the same as one
 * left out. Nothing is validated here: the domain validates the members that are sent (ADR-0050).
 */
public record UpdateProductRequest(String name, String description, MoneyRequest price) {

	Optional<String> newName() {
		return Optional.ofNullable(name);
	}

	Optional<String> newDescription() {
		return Optional.ofNullable(description);
	}

	Optional<BigDecimal> newPriceAmount() {
		return Optional.ofNullable(price).map(MoneyRequest::amount);
	}

	Optional<Currency> newPriceCurrency() {
		return Optional.ofNullable(price).map(MoneyRequest::currency);
	}

}
