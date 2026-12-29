package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ProblemAssertions.assertFieldProblem;
import static com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ProblemAssertions.assertProblem;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import com.vromero.portfolio.shared_kernel.application.TemporarilyUnavailableException;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;
import com.vromero.portfolio.shared_kernel.domain.NotFoundException;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.InvalidFilterException;
import com.vromero.portfolio.shared_kernel.domain.number.NegativeValueException;
import com.vromero.portfolio.shared_kernel.domain.text.BlankValueException;
import com.vromero.portfolio.shared_kernel.domain.time.InvalidInstantException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class ApiExceptionHandlerTest {

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T10:15:30Z"), ZoneOffset.UTC);

	private static final MockHttpServletRequest REQUEST = new MockHttpServletRequest("POST",
			ProblemAssertions.REQUEST_PATH);

	private final ApiExceptionHandler handler = new ApiExceptionHandler(CLOCK);

	@Test
	void answersAnInvalidValueWithBadRequestNamingTheField() {
		// Given a value rejected by the domain
		BlankValueException exception = new BlankValueException("city");

		// When it is handled
		ProblemDetail problem = handler.handleInvalidValue(exception, REQUEST);

		// Then the response is a bad request with the code, the field and the message of the exception
		assertFieldProblem(HttpStatus.BAD_REQUEST, BlankValueException.CODE, "city", "city must not be blank",
				problem);
	}

	@Test
	void namesAnInvalidValueAsTheBodyOfTheRequestDoes() throws NoSuchMethodException {
		// Given a value that the domain names price, received as unitPrice in the body of the request
		MockHttpServletRequest request = new MockHttpServletRequest("POST", ProblemAssertions.REQUEST_PATH);
		request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE,
				new HandlerMethod(new SampleController(), "place", PricedRequest.class));
		NegativeValueException exception = new NegativeValueException("price", new BigDecimal("-1"));

		// When it is handled
		ProblemDetail problem = handler.handleInvalidValue(exception, request);

		// Then the field and the detail name it as the body does
		assertFieldProblem(HttpStatus.BAD_REQUEST, NegativeValueException.CODE, "unitPrice",
				"unitPrice must not be negative: -1", problem);
	}

	@Test
	void namesARejectedFilterAsTheParameterOfTheQueryString() {
		// Given a value of a filter rejected by the domain, named by the domain after its field
		InvalidFilterException exception = new InvalidFilterException("createdAt", FilterOperator.LT,
				new InvalidInstantException("createdAt", "yesterday"));

		// When it is handled
		ProblemDetail problem = handler.handleInvalidValue(exception, REQUEST);

		// Then the field and the detail name the parameter of the filter, as the client sent it
		assertFieldProblem(HttpStatus.BAD_REQUEST, InvalidInstantException.CODE, "createdAt[lt]",
				"createdAt[lt] must be an ISO-8601 instant, such as 2026-01-01T00:00:00Z, but was yesterday",
				problem);
	}

	@Test
	void answersAQueryParameterOfAWrongSyntaxAsAnInvalidFormat() {
		// Given a filter of a search sent without its operator
		InvalidQueryParameterException exception = new InvalidQueryParameterException("status");

		// When it is handled
		ProblemDetail problem = handler.handleApi(exception, REQUEST);

		// Then the response is a bad request of an invalid format that names the parameter
		assertFieldProblem(HttpStatus.BAD_REQUEST, "request.invalid-format", "status", "status has an invalid format",
				problem);
	}

	@Test
	void answersAMissingAggregateWithNotFound() {
		// Given an operation on an aggregate that does not exist
		NotFoundException exception = new NotFoundException("order.not-found",
				"order 0b7e4a1e-6f0c-4a8e-9d1b-2f3c4d5e6f70 does not exist");

		// When it is handled
		ProblemDetail problem = handler.handleNotFound(exception, REQUEST);

		// Then the response is not found, with the code and the message of the exception
		assertProblem(HttpStatus.NOT_FOUND, "order.not-found", "order 0b7e4a1e-6f0c-4a8e-9d1b-2f3c4d5e6f70 does not exist",
				problem);
	}

	@Test
	void answersABrokenBusinessRuleWithConflict() {
		// Given a business rule broken by an operation
		BusinessRuleViolationException exception = new BusinessRuleViolationException("order.status-not-allowed",
				"order cannot be confirmed in status REJECTED");

		// When it is handled
		ProblemDetail problem = handler.handleBusinessRuleViolation(exception, REQUEST);

		// Then the response is a conflict with the code and the message of the exception
		assertProblem(HttpStatus.CONFLICT, "order.status-not-allowed", "order cannot be confirmed in status REJECTED",
				problem);
	}

	@Test
	void answersADependencyThatCannotAnswerNowWithServiceUnavailable() {
		// Given something that a use case needs, which cannot answer now
		SampleUnavailableException exception = new SampleUnavailableException(new IOException("Connection refused"));

		// When it is handled
		ProblemDetail problem = handler.handleTemporarilyUnavailable(exception, REQUEST);

		// Then the response is a service unavailable with the code and the message, without the cause
		assertProblem(HttpStatus.SERVICE_UNAVAILABLE, "sample.unavailable", "The sample is not available now",
				problem);
	}

	@Test
	void answersAnApiExceptionWithItsStatusAndCode() {
		// Given an error in the use of HTTP
		SampleApiException exception = new SampleApiException();

		// When it is handled
		ProblemDetail problem = handler.handleApi(exception, REQUEST);

		// Then the response has the status, the code and the message of the exception
		assertProblem(HttpStatus.PRECONDITION_REQUIRED, "sample.required", "Sample header is required", problem);
	}

	@Test
	void answersAnApiExceptionAboutAPartOfTheRequestNamingIt() {
		// Given a request that changes a resource without saying which version it read
		IfMatchRequiredException exception = new IfMatchRequiredException();

		// When it is handled
		ProblemDetail problem = handler.handleApi(exception, REQUEST);

		// Then the response has the status, the code and the message of the exception, and names the header
		assertFieldProblem(HttpStatus.PRECONDITION_REQUIRED, IfMatchRequiredException.CODE, "If-Match",
				"If-Match is required: send the ETag of the resource as you read it", problem);
	}

	@Test
	void answersAnUnexpectedExceptionWithoutExposingIt() {
		// Given an unexpected exception with internal details
		IllegalStateException exception = new IllegalStateException("connection to db-host:5432 refused");

		// When it is handled
		ProblemDetail problem = handler.handleUnexpected(exception, REQUEST);

		// Then the response is an internal error with a generic detail
		assertProblem(HttpStatus.INTERNAL_SERVER_ERROR, Problems.INTERNAL_ERROR, Problems.UNEXPECTED_DETAIL, problem);
	}

	@Test
	void answersABodyThatIsNotJsonAsMalformed() {
		// Given a body that is not JSON
		HttpMessageNotReadableException exception = notReadable("{ not json");

		// When it is handled
		ProblemDetail problem = handle(exception);

		// Then the response is a bad request for a malformed body
		assertProblem(HttpStatus.BAD_REQUEST, ApiExceptionHandler.MALFORMED_BODY, "The request body could not be read",
				problem);
	}

	@Test
	void answersAValueOfTheWrongTypeNamingItsJsonPath() {
		// Given a body with a nested value that is not a UUID
		HttpMessageNotReadableException exception = notReadable("{\"lines\": [{\"productId\": \"not-a-uuid\"}]}");

		// When it is handled
		ProblemDetail problem = handle(exception);

		// Then the response is a bad request for an invalid format, naming the path of the value
		assertFieldProblem(HttpStatus.BAD_REQUEST, ApiExceptionHandler.INVALID_FORMAT, "lines[0].productId",
				"lines[0].productId has an invalid format", problem);
	}

	@Test
	void answersAParameterOfTheWrongTypeNamingIt() {
		// Given a path variable that is not a UUID
		TypeMismatchException exception = new TypeMismatchException("not-a-uuid", UUID.class);
		exception.initPropertyName("id");

		// When it is handled
		ProblemDetail problem = handle(exception);

		// Then the response is a bad request for an invalid format, naming the parameter
		assertFieldProblem(HttpStatus.BAD_REQUEST, ApiExceptionHandler.INVALID_FORMAT, "id", "id has an invalid format",
				problem);
	}

	@Test
	void answersOtherSpringMvcErrorsWithACodeDerivedFromTheStatus() {
		// Given a request with a method the resource does not support
		HttpRequestMethodNotSupportedException exception = new HttpRequestMethodNotSupportedException("DELETE");

		// When it is handled
		ProblemDetail problem = handle(exception);

		// Then the response keeps the status and detail of Spring, with a code derived from the status
		assertProblem(HttpStatus.METHOD_NOT_ALLOWED, "request.method-not-allowed",
				"Method 'DELETE' is not supported.", problem);
	}

	private ProblemDetail handle(Exception exception) {
		WebRequest request = new ServletWebRequest(REQUEST);
		ResponseEntity<Object> response = catchResponse(exception, request);
		assertThat(response.getBody()).isInstanceOf(ProblemDetail.class);
		return (ProblemDetail) response.getBody();
	}

	private ResponseEntity<Object> catchResponse(Exception exception, WebRequest request) {
		try {
			return handler.handleException(exception, request);
		}
		catch (Exception unexpected) {
			throw new AssertionError("Spring MVC exception not handled", unexpected);
		}
	}

	private static HttpMessageNotReadableException notReadable(String body) {
		JacksonException cause = catchThrowableOfType(JacksonException.class,
				() -> JsonMapper.builder().build().readValue(body, SampleRequest.class));
		return new HttpMessageNotReadableException("Failed to read request", cause,
				new MockHttpInputMessage(body.getBytes()));
	}

	private record SampleRequest(List<SampleLine> lines) {
	}

	private record SampleLine(UUID productId) {
	}

	private static final class SampleUnavailableException extends TemporarilyUnavailableException {

		private SampleUnavailableException(Throwable cause) {
			super("sample.unavailable", "The sample is not available now", cause);
		}

	}

	private static final class SampleApiException extends ApiException {

		SampleApiException() {
			super(HttpStatus.PRECONDITION_REQUIRED, "sample.required", "Sample header is required");
		}

	}

	@DomainName(origin = "price", target = "unitPrice")
	record PricedRequest(BigDecimal unitPrice) {
	}

	static class SampleController {

		public void place(@RequestBody PricedRequest request) {
		}

	}

}
