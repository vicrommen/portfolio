package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.net.URI;
import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Builds the error responses of the API: RFC 9457 problem details with the extra properties of
 * ADR-0046, shared by every exception handler.
 * <p>
 * Every problem it returns is complete: it has its code, the path of the request as its instance and
 * a new error id, and the exception has been logged with that id.
 */
final class Problems {

	/** Stable, machine-readable type of the error. */
	static final String CODE = "code";

	/** Identifier of this occurrence of the error, also written to the log. */
	static final String ERROR_ID = "errorId";

	/** Public name of the rejected value, when the error is caused by one. */
	static final String FIELD = "field";

	static final String INTERNAL_ERROR = "server.internal-error";
	static final String UNEXPECTED_DETAIL = "An unexpected error occurred";

	private static final Log log = LogFactory.getLog(Problems.class);

	private final Clock clock;

	/** @param clock the clock that stamps the error ids */
	Problems(Clock clock) {
		this.clock = Objects.requireNonNull(clock, "clock must not be null");
	}

	/** A problem with its status, code and detail, about the given request. */
	ProblemDetail of(HttpStatusCode status, String code, String detail, HttpServletRequest request,
			Exception exception) {
		return complete(create(status, code, detail), request, exception);
	}

	/** A problem caused by a rejected value, which also names the value. */
	ProblemDetail ofField(HttpStatusCode status, String code, String field, String detail,
			HttpServletRequest request, Exception exception) {
		ProblemDetail problem = create(status, code, detail);
		problem.setProperty(FIELD, field);
		return complete(problem, request, exception);
	}

	/** An unexpected error, which never exposes its cause: it is only logged. */
	ProblemDetail unexpected(HttpServletRequest request, Exception exception) {
		return of(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR, UNEXPECTED_DETAIL, request, exception);
	}

	/**
	 * Completes a problem built by Spring MVC with what it lacks: the path of the request as its
	 * instance, a code derived from its status ({@code request.method-not-allowed}, or
	 * {@code server.<status>} for server errors) and an error id. A complete problem is returned as it
	 * is, so it is never identified or logged twice.
	 */
	ProblemDetail complete(ProblemDetail problem, HttpServletRequest request, Exception exception) {
		if (problem.getInstance() == null && request != null) {
			problem.setInstance(URI.create(request.getRequestURI()));
		}
		if (!hasProperty(problem, CODE)) {
			problem.setProperty(CODE, codeOf(HttpStatusCode.valueOf(problem.getStatus())));
		}
		if (!hasProperty(problem, ERROR_ID)) {
			identify(problem, exception);
		}
		return problem;
	}

	private static ProblemDetail create(HttpStatusCode status, String code, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setProperty(CODE, code);
		return problem;
	}

	/**
	 * Assigns a new error id to the problem and logs the exception with it: server errors (5xx) at
	 * ERROR with the stack trace, client errors (4xx) at INFO in one line.
	 */
	private void identify(ProblemDetail problem, Exception exception) {
		String errorId = ErrorId.generate(clock);
		problem.setProperty(ERROR_ID, errorId);
		String summary = errorId + " " + problem.getStatus() + " " + problem.getProperties().get(CODE);
		if (HttpStatusCode.valueOf(problem.getStatus()).is5xxServerError()) {
			log.error(summary, exception);
		}
		else {
			log.info(summary + ": " + exception.getMessage());
		}
	}

	private static boolean hasProperty(ProblemDetail problem, String name) {
		Map<String, Object> properties = problem.getProperties();
		return properties != null && properties.containsKey(name);
	}

	private static String codeOf(HttpStatusCode statusCode) {
		String prefix = statusCode.is5xxServerError() ? "server." : "request.";
		HttpStatus status = HttpStatus.resolve(statusCode.value());
		String name = status == null ? String.valueOf(statusCode.value())
				: status.name().toLowerCase(Locale.ROOT).replace('_', '-');
		return prefix + name;
	}

}
