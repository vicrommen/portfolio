package com.vromero.portfolio.shared_kernel.utils.assertions.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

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
	 * The response answers the expected problem: its status, as {@code application/problem+json}, and a
	 * body that is the expected problem ({@link #assertProblem}). The body is read only once the status
	 * is checked, so an unexpected answer fails with its status.
	 */
	public static void assertAnswers(ProblemDetail expected, ResponseSpec actual) {
		actual.expectStatus().isEqualTo(expected.getStatus())
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON);
		assertProblem(expected, actual.expectBody(ProblemDetail.class).returnResult().getResponseBody());
	}

	/**
	 * The response rejects the request as unauthenticated: a 401 as {@code application/problem+json},
	 * with the expected challenge in {@code WWW-Authenticate} and the expected problem as its body.
	 */
	public static void assertUnauthorized(String expectedChallenge, ProblemDetail expected,
			ResponseEntity<ProblemDetail> actual) {
		assertThat(actual.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(actual.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE)).isEqualTo(expectedChallenge);
		assertThat(actual.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
		assertProblem(expected, actual.getBody());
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

}
