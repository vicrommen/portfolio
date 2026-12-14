package com.vromero.portfolio.shared_kernel.utils.assertions.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Reusable assertions for the error responses of a REST API, as answered over HTTP: RFC 9457
 * problem details with the extra properties of ADR-0046.
 */
public final class ProblemDetailAssertions {

	/** Any error id: {@code E-<UTC timestamp>-<8 hex digits>}. */
	private static final String ERROR_ID_PATTERN = "E-\\d{8}T\\d{6}Z-[0-9a-f]{8}";

	private static final String ERROR_ID = "errorId";

	private ProblemDetailAssertions() {
	}

	/**
	 * The problem is the expected one (built by {@link ProblemDetailMother}): the default type, and the
	 * same title, status, detail, instance, code and field, if any. Its error id can be any.
	 */
	public static void assertProblem(ProblemDetail expected, ProblemDetail actual) {
		assertThat(actual).isNotNull();
		// RFC 9457: an absent type means about:blank, and Spring omits it
		assertThat(actual.getType()).isIn(null, URI.create("about:blank"));
		assertThat(actual.getTitle()).isEqualTo(expected.getTitle());
		assertThat(actual.getStatus()).isEqualTo(expected.getStatus());
		assertThat(actual.getDetail()).isEqualTo(expected.getDetail());
		assertThat(actual.getInstance()).isEqualTo(expected.getInstance());
		assertThat(actual.getProperties())
				.hasEntrySatisfying(ERROR_ID, errorId -> assertThat(errorId.toString()).matches(ERROR_ID_PATTERN));
		assertThat(actual.getProperties()).usingRecursiveComparison()
				.ignoringFields(ERROR_ID)
				.isEqualTo(expected.getProperties());
	}

	/** The problem is complete, as {@link #assertProblem(ProblemDetail, ProblemDetail)} checks, and names no field. */
	public static void assertProblem(HttpStatus expectedStatus, String expectedCode, String expectedDetail,
			String expectedInstance, ProblemDetail actual) {
		assertProblem(ProblemDetailMother.of(expectedStatus, expectedCode, expectedDetail, expectedInstance), actual);
	}

	/** The problem is complete, as {@link #assertProblem(ProblemDetail, ProblemDetail)} checks, and names the rejected field. */
	public static void assertFieldProblem(HttpStatus expectedStatus, String expectedCode, String expectedField,
			String expectedDetail, String expectedInstance, ProblemDetail actual) {
		assertProblem(ProblemDetailMother.ofField(expectedStatus, expectedCode, expectedField, expectedDetail,
				expectedInstance), actual);
	}

}
