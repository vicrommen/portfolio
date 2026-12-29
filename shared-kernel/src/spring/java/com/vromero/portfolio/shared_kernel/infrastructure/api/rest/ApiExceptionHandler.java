package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.time.Clock;
import java.util.Optional;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.vromero.portfolio.shared_kernel.application.TemporarilyUnavailableException;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;
import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;
import com.vromero.portfolio.shared_kernel.domain.NotFoundException;
import com.vromero.portfolio.shared_kernel.domain.criteria.InvalidFilterException;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Translates exceptions into the standard error responses of every microservice: RFC 9457 problem
 * details with a {@code code} and an {@code errorId}, and a {@code field} when a value is rejected
 * (ADR-0046).
 * <ul>
 * <li>{@link InvalidValueException}: 400, with the code and the field of the exception.</li>
 * <li>{@link NotFoundException}: 404, with the code of the exception.</li>
 * <li>{@link BusinessRuleViolationException}: 409, with the code of the exception.</li>
 * <li>{@link TemporarilyUnavailableException}: 503, with the code of the exception.</li>
 * <li>{@link ApiException}: its status and code.</li>
 * <li>Spring MVC exceptions (unreadable body, unsupported method, ...): the status of Spring, with
 * a code derived from it ({@code request.method-not-allowed}). A body or a parameter that cannot
 * be converted to its type gives {@value #INVALID_FORMAT} with the field.</li>
 * <li>Any other exception: 500, without exposing any detail of it.</li>
 * </ul>
 * Persistence exceptions are translated by {@link PersistenceExceptionHandler}.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	static final String INVALID_FORMAT = "request.invalid-format";
	static final String MALFORMED_BODY = "request.malformed-body";

	private final Problems problems;
	private final DomainFieldNames domainFieldNames = new DomainFieldNames();

	/** @param clock the clock that stamps the error ids */
	public ApiExceptionHandler(Clock clock) {
		this.problems = new Problems(clock);
	}

	/**
	 * A value rejected by the domain, named as the request holds it ({@link #requestNameOf}), in both the
	 * field and the detail.
	 */
	@ExceptionHandler(InvalidValueException.class)
	ProblemDetail handleInvalidValue(InvalidValueException exception, HttpServletRequest request) {
		String field = requestNameOf(exception, request);
		return problems.ofField(HttpStatus.BAD_REQUEST, exception.code(), field, exception.messageNaming(field),
				request, exception);
	}

	/**
	 * The name of the request that holds a value rejected by the domain. A rejected filter of a search is
	 * named as the parameter of its query string ({@link FilterParameter}), such as {@code createdAt[lt]},
	 * so that it is told apart from the other filters on the same field. Any other value has its name
	 * translated into the request ({@link DomainName}).
	 */
	private String requestNameOf(InvalidValueException exception, HttpServletRequest request) {
		if (exception instanceof InvalidFilterException filter) {
			return new FilterParameter(filter.filterField(), filter.operator()).name();
		}
		return domainFieldNames.toRequestPath(exception.field(), request);
	}

	@ExceptionHandler(NotFoundException.class)
	ProblemDetail handleNotFound(NotFoundException exception, HttpServletRequest request) {
		return problems.of(HttpStatus.NOT_FOUND, exception.code(), exception.getMessage(), request, exception);
	}

	@ExceptionHandler(BusinessRuleViolationException.class)
	ProblemDetail handleBusinessRuleViolation(BusinessRuleViolationException exception, HttpServletRequest request) {
		return problems.of(HttpStatus.CONFLICT, exception.code(), exception.getMessage(), request, exception);
	}

	@ExceptionHandler(TemporarilyUnavailableException.class)
	ProblemDetail handleTemporarilyUnavailable(TemporarilyUnavailableException exception,
			HttpServletRequest request) {
		return problems.of(HttpStatus.SERVICE_UNAVAILABLE, exception.code(), exception.getMessage(), request,
				exception);
	}

	@ExceptionHandler(ApiException.class)
	ProblemDetail handleApi(ApiException exception, HttpServletRequest request) {
		if (exception.field() == null) {
			return problems.of(exception.status(), exception.code(), exception.getMessage(), request, exception);
		}
		return problems.ofField(exception.status(), exception.code(), exception.field(), exception.getMessage(),
				request, exception);
	}

	@ExceptionHandler(Exception.class)
	ProblemDetail handleUnexpected(Exception exception, HttpServletRequest request) {
		return problems.unexpected(request, exception);
	}

	/**
	 * A body that is not JSON, or whose JSON does not match the request: a value of the wrong type
	 * names its field.
	 */
	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem = fieldOf(exception)
				.map(field -> invalidFormat(status, field, request, exception))
				.orElseGet(() -> problems.of(status, MALFORMED_BODY, "The request body could not be read",
						servletRequestOf(request), exception));
		return handleExceptionInternal(exception, problem, headers, status, request);
	}

	/** A path variable or a request parameter that cannot be converted to its type. */
	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException exception, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		String field = exception.getPropertyName();
		ProblemDetail problem = field == null ? null : invalidFormat(status, field, request, exception);
		return handleExceptionInternal(exception, problem, headers, status, request);
	}

	/**
	 * Every Spring MVC error goes through here: completes the problems that Spring builds, which lack
	 * the instance, a code and an error id. The problems built by this handler are already complete.
	 */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		ResponseEntity<Object> response = super.handleExceptionInternal(exception, body, headers, statusCode,
				request);
		if (response != null && response.getBody() instanceof ProblemDetail problem) {
			problems.complete(problem, servletRequestOf(request), exception);
		}
		return response;
	}

	private ProblemDetail invalidFormat(HttpStatusCode status, String field, WebRequest request,
			Exception exception) {
		return problems.ofField(status, INVALID_FORMAT, field, field + " has an invalid format",
				servletRequestOf(request), exception);
	}

	/** The servlet request behind the request of Spring MVC, or {@code null} if there is none. */
	private static HttpServletRequest servletRequestOf(WebRequest request) {
		return request instanceof NativeWebRequest nativeRequest
				? nativeRequest.getNativeRequest(HttpServletRequest.class)
				: null;
	}

	/** The JSON path of the value that does not match its type (for example, {@code lines[0].productId}). */
	private static Optional<String> fieldOf(HttpMessageNotReadableException exception) {
		for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
			if (cause instanceof MismatchedInputException mismatch) {
				String path = pathOf(mismatch);
				return path.isEmpty() ? Optional.empty() : Optional.of(path);
			}
		}
		return Optional.empty();
	}

	private static String pathOf(JacksonException exception) {
		StringBuilder path = new StringBuilder();
		for (JacksonException.Reference reference : exception.getPath()) {
			if (reference.getPropertyName() != null) {
				if (!path.isEmpty()) {
					path.append('.');
				}
				path.append(reference.getPropertyName());
			}
			else if (reference.getIndex() >= 0) {
				path.append('[').append(reference.getIndex()).append(']');
			}
		}
		return path.toString();
	}

}
