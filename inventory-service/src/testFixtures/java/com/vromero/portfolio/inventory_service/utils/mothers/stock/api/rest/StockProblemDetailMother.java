package com.vromero.portfolio.inventory_service.utils.mothers.stock.api.rest;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Creates the error responses of the stock API, written with literal codes and details, never with the
 * constants of the service (ADR-0051).
 */
public final class StockProblemDetailMother {

	private static final String SEARCH = "/api/v1/stocks";

	private StockProblemDetailMother() {
	}

	/** A search of stocks with a part of its query string of a wrong format, named as it was sent. */
	public static ProblemDetail searchWithInvalidFormat(String field) {
		return ProblemDetailMother.invalidFormat(field, SEARCH);
	}

	/** A search of stocks with a value of its query string that breaks a rule of the domain. */
	public static ProblemDetail searchWithInvalidValue(String code, String field, String detail) {
		return ProblemDetailMother.invalidValue(code, field, detail, SEARCH);
	}

	/** The product has no stock. */
	public static ProblemDetail notFound(UUID productId, String instance) {
		return ProblemDetailMother.of(HttpStatus.NOT_FOUND, "stock.not-found",
				"stock does not exist for products: " + productId, instance);
	}

	/** More units leave than the stock has. */
	public static ProblemDetail insufficient(UUID productId, int available, int change, String instance) {
		return ProblemDetailMother.of(HttpStatus.CONFLICT, "stock.insufficient", "stock of product " + productId
				+ " has " + available + " units, so it cannot be changed by " + change, instance);
	}

	/** More units enter than the stock can hold. */
	public static ProblemDetail limitExceeded(UUID productId, int available, int change, String instance) {
		return ProblemDetailMother.of(HttpStatus.CONFLICT, "stock.quantity-limit-exceeded",
				"stock of product " + productId + " has " + available + " units, so it cannot be changed by " + change
						+ ": the maximum is 2147483647",
				instance);
	}

	/** The id of the operation was already used with other products or units. */
	public static ProblemDetail conflictingMovement(UUID movementId, String instance) {
		return ProblemDetailMother.of(HttpStatus.CONFLICT, "stock.conflicting-movement",
				"movement " + movementId + " was already applied with other products or units", instance);
	}

	/** The request adjusts the stock of the same product more than once. */
	public static ProblemDetail repeatedProduct(UUID productId, String instance) {
		return ProblemDetailMother.ofField(HttpStatus.BAD_REQUEST, "request.repeated-product", "adjustments",
				"adjustments must not repeat a product, but repeated " + productId, instance);
	}

}
