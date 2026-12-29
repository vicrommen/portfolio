package com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Creates the error responses of the product API, written with literal codes and details, never with
 * the constants of the service (ADR-0051).
 */
public final class ProductProblemDetailMother {

	/** The path of the search of products, the instance of its problems. */
	private static final String SEARCH = "/api/v1/products";

	/** The path of the search of available products, the instance of its problems. */
	private static final String SEARCH_AVAILABLE = "/api/v1/available-products";

	private ProductProblemDetailMother() {
	}

	/** A search of products with a part of its query string of a wrong format, named as it was sent. */
	public static ProblemDetail searchWithInvalidFormat(String field) {
		return ProblemDetailMother.invalidFormat(field, SEARCH);
	}

	/** A search of products with a value of its query string that breaks a rule of the domain. */
	public static ProblemDetail searchWithInvalidValue(String code, String field, String detail) {
		return ProblemDetailMother.invalidValue(code, field, detail, SEARCH);
	}

	/** A search of available products with a part of its query string of a wrong format, named as it was sent. */
	public static ProblemDetail searchAvailableWithInvalidFormat(String field) {
		return ProblemDetailMother.invalidFormat(field, SEARCH_AVAILABLE);
	}

	/** A search of available products with a value of its query string that breaks a rule of the domain. */
	public static ProblemDetail searchAvailableWithInvalidValue(String code, String field, String detail) {
		return ProblemDetailMother.invalidValue(code, field, detail, SEARCH_AVAILABLE);
	}

	/**
	 * The id of the path of the request is a UUID, but not of version 4, as the ids of products are,
	 * answered to a request to the given path. It is named as the variable of the path.
	 */
	public static ProblemDetail idNotVersion4(UUID id, String instance) {
		return ProblemDetailMother.notVersion4Uuid("id", id, instance);
	}

	/** The product with the given id does not exist, answered to a request to the given path. */
	public static ProblemDetail notFound(UUID id, String instance) {
		return ProblemDetailMother.of(HttpStatus.NOT_FOUND, "product.not-found", "product " + id + " does not exist",
				instance);
	}

}
