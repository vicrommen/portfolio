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

}
