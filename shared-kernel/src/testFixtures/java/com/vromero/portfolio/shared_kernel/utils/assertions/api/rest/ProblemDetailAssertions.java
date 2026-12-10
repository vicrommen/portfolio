package com.vromero.portfolio.shared_kernel.utils.assertions.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/**
 * Reusable assertions for the error responses of a REST API, as answered over HTTP: RFC 9457
 * problem details with the extra properties of ADR-0046.
 */
public final class ProblemDetailAssertions {

	/** Any error id: {@code E-<UTC timestamp>-<8 hex digits>}. */
	private static final String ERROR_ID_PATTERN = "E-\\d{8}T\\d{6}Z-[0-9a-f]{8}";

	private static final String CODE = "code";
	private static final String FIELD = "field";
	private static final String ERROR_ID = "errorId";

	private ProblemDetailAssertions() {
	}

	/**
	 * The problem has every standard member (the default type, the title of its status, the status,
	 * the detail and the path of the request as its instance), the code and an error id, and names no
	 * field.
	 */
	public static void assertProblem(HttpStatus expectedStatus, String expectedCode, String expectedDetail,
			String expectedInstance, ProblemDetail actual) {
		assertStandardMembers(expectedStatus, expectedCode, expectedDetail, expectedInstance, actual);
		assertThat(actual.getProperties()).doesNotContainKey(FIELD);
	}

	/** The problem is complete, as {@link #assertProblem} checks, and names the rejected field. */
	public static void assertFieldProblem(HttpStatus expectedStatus, String expectedCode, String expectedField,
			String expectedDetail, String expectedInstance, ProblemDetail actual) {
		assertStandardMembers(expectedStatus, expectedCode, expectedDetail, expectedInstance, actual);
		assertThat(actual.getProperties()).containsEntry(FIELD, expectedField);
	}

	private static void assertStandardMembers(HttpStatus expectedStatus, String expectedCode, String expectedDetail,
			String expectedInstance, ProblemDetail actual) {
		assertThat(actual).isNotNull();
		// RFC 9457: an absent type means about:blank, and Spring omits it
		assertThat(actual.getType()).isIn(null, URI.create("about:blank"));
		assertThat(actual.getTitle()).isEqualTo(expectedStatus.getReasonPhrase());
		assertThat(actual.getStatus()).isEqualTo(expectedStatus.value());
		assertThat(actual.getDetail()).isEqualTo(expectedDetail);
		assertThat(actual.getInstance()).isEqualTo(URI.create(expectedInstance));
		assertThat(actual.getProperties())
				.containsEntry(CODE, expectedCode)
				.hasEntrySatisfying(ERROR_ID, errorId -> assertThat(errorId.toString()).matches(ERROR_ID_PATTERN));
	}

}
