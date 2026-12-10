package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Checks the error responses of the exception handlers (ADR-0046). */
final class ProblemAssertions {

	/** The path of the request that every test sends. */
	static final String REQUEST_PATH = "/api/v1/samples";

	/** The error id of an error stamped by the clock of the tests, 2026-12-09T10:15:30Z. */
	static final String ERROR_ID_PATTERN = "E-20261209T101530Z-[0-9a-f]{8}";

	private ProblemAssertions() {
	}

	static void assertProblem(HttpStatus expectedStatus, String expectedCode, String expectedDetail,
			ProblemDetail actual) {
		assertThat(actual.getStatus()).isEqualTo(expectedStatus.value());
		assertThat(actual.getDetail()).isEqualTo(expectedDetail);
		assertThat(actual.getInstance()).isEqualTo(URI.create(REQUEST_PATH));
		assertThat(actual.getProperties())
				.containsEntry(Problems.CODE, expectedCode)
				.doesNotContainKey(Problems.FIELD)
				.hasEntrySatisfying(Problems.ERROR_ID, errorId -> assertThat(errorId.toString()).matches(ERROR_ID_PATTERN));
	}

	static void assertFieldProblem(HttpStatus expectedStatus, String expectedCode, String expectedField,
			String expectedDetail, ProblemDetail actual) {
		assertThat(actual.getStatus()).isEqualTo(expectedStatus.value());
		assertThat(actual.getDetail()).isEqualTo(expectedDetail);
		assertThat(actual.getInstance()).isEqualTo(URI.create(REQUEST_PATH));
		assertThat(actual.getProperties())
				.containsEntry(Problems.CODE, expectedCode)
				.containsEntry(Problems.FIELD, expectedField)
				.hasEntrySatisfying(Problems.ERROR_ID, errorId -> assertThat(errorId.toString()).matches(ERROR_ID_PATTERN));
	}

}
