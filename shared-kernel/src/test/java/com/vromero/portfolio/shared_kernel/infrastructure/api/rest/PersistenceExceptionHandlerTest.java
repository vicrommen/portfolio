package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ProblemAssertions.assertProblem;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.TransactionTimedOutException;

class PersistenceExceptionHandlerTest {

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T10:15:30Z"), ZoneOffset.UTC);

	private final PersistenceExceptionHandler handler = new PersistenceExceptionHandler(CLOCK);

	@Test
	void answersAVersionConflictWithPreconditionFailed() {
		// Given an aggregate changed after the version a request is based on
		OptimisticLockingFailureException exception = new OptimisticLockingFailureException("Row was updated");

		// When it is handled
		ProblemDetail problem = handler.handleVersionConflict(exception,
				new MockHttpServletRequest("PUT", ProblemAssertions.REQUEST_PATH));

		// Then the response is a failed precondition for a version conflict
		assertProblem(HttpStatus.PRECONDITION_FAILED, PersistenceExceptionHandler.VERSION_CONFLICT,
				"The resource was changed by another request: read it again and retry", problem);
	}

	@ParameterizedTest
	@MethodSource("timeouts")
	void answersATimeoutWithServiceUnavailable(Exception exception) {
		// Given a transaction that exceeded its time limit, during a query or before one
		// When it is handled
		ProblemDetail problem = handler.handleTimeout(exception,
				new MockHttpServletRequest("POST", ProblemAssertions.REQUEST_PATH));

		// Then the response tells that it can be retried, without exposing the cause
		assertProblem(HttpStatus.SERVICE_UNAVAILABLE, "server.timeout",
				"The request took too long and changed nothing: retry it", problem);
	}

	static Stream<Exception> timeouts() {
		return Stream.of(new QueryTimeoutException("canceling statement due to user request"),
				new TransactionTimedOutException("Transaction timed out"));
	}

}
