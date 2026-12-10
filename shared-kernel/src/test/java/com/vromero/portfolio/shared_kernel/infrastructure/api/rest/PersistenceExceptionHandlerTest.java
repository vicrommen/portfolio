package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ProblemAssertions.assertProblem;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;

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

}
