package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.time.Clock;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Translates into the standard error response (ADR-0046) the persistence exceptions that a client can
 * react to:
 * <ul>
 * <li>{@link OptimisticLockingFailureException}, let through by the write repositories (ADR-0036): 412,
 * {@value #VERSION_CONFLICT}, because the aggregate was changed after the version the request is based
 * on.</li>
 * <li>{@link QueryTimeoutException} and {@link TransactionTimedOutException}: 503, {@value #TIMEOUT},
 * because the transaction exceeded its time limit, so it was rolled back and can be retried. The first
 * one is raised when the limit interrupts a query, such as one that waits for a locked row, and the
 * second one when a query starts after the limit.</li>
 * </ul>
 * Any other persistence exception, including a duplicated key, is a bug and is answered with a 500 by
 * {@link ApiExceptionHandler}. This handler runs before {@link ApiExceptionHandler}, whose handler for
 * any exception would otherwise answer them with a 500. Only registered in the microservices that use
 * Spring's data access exceptions.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PersistenceExceptionHandler {

	static final String VERSION_CONFLICT = "resource.version-conflict";
	static final String TIMEOUT = "server.timeout";

	private final Problems problems;

	/** @param clock the clock that stamps the error ids */
	public PersistenceExceptionHandler(Clock clock) {
		this.problems = new Problems(clock);
	}

	@ExceptionHandler(OptimisticLockingFailureException.class)
	ProblemDetail handleVersionConflict(OptimisticLockingFailureException exception, HttpServletRequest request) {
		return problems.of(HttpStatus.PRECONDITION_FAILED, VERSION_CONFLICT,
				"The resource was changed by another request: read it again and retry", request, exception);
	}

	@ExceptionHandler({ QueryTimeoutException.class, TransactionTimedOutException.class })
	ProblemDetail handleTimeout(Exception exception, HttpServletRequest request) {
		return problems.of(HttpStatus.SERVICE_UNAVAILABLE, TIMEOUT,
				"The request took too long and changed nothing: retry it", request, exception);
	}

}
