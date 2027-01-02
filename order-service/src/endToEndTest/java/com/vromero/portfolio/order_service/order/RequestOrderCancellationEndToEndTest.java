package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertRepresents;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertSameState;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertStillIn;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertStoredWithCancellationRequested;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertPublishedAsCancellationRequested;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertProblem;
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertNothingPublished;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient.RequestBodySpec;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.AbstractEndToEndTest;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.requestcancellation.RequestOrderCancellationRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.OrderProblemDetailMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.requestcancellation.RequestOrderCancellationRequestMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Use case: a customer requests the cancellation of an order, {@code POST /api/v1/orders/{id}/cancel}
 * (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the order answered with its new ETag and stored with the
 * requested cancellation, a repeated request, the statuses that do not allow it, every rejected reason,
 * and the errors of {@code If-Match} and of the order.
 */
class RequestOrderCancellationEndToEndTest extends AbstractEndToEndTest {

	private static final String ORDERS = "/api/v1/orders";

	/** Stores the orders that the tests start from. */
	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Test
	void storesTheRequestedCancellationAndAnswersTheOrderWithItsNewETag() {
		// Given a confirmed order, read by the client with its ETag
		UUID id = storedOrderId();
		RequestOrderCancellationRequest request = RequestOrderCancellationRequestMother.random();
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		// When its cancellation is requested
		OrderResponse response = cancel(id, "\"0\"", request)
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", "\"1\"")
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();

		// Then it is stored with the requested cancellation and its reason
		Order stored = stored(id);
		assertStoredWithCancellationRequested(CancellationReason.of(request.cancellationReason()), stored);

		// And the response is the stored order
		assertRepresents(stored, response);

		// And the event of its cancellation having been requested is stored in the outbox, to be published
		assertPublishedAsCancellationRequested(stored, events, outboxEventReader.findByAggregateId(id));
	}

	@Test
	void answersTheOrderUnchangedWhenTheSameCancellationIsRequestedAgain() {
		// Given an order whose cancellation was requested, and a client that did not get the response
		UUID id = storedOrderId();
		RequestOrderCancellationRequest request = RequestOrderCancellationRequestMother.random();
		cancel(id, "\"0\"", request).expectStatus().isOk();
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		// When it sends the same request again, with the ETag it read before
		OrderResponse response = cancel(id, "\"0\"", request)
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", "\"1\"")
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();

		// Then nothing changes: the order is answered as it is stored, with its current ETag
		assertRepresents(stored(id), response);

		// And no event is published
		assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
	}

	@Test
	void rejectsAnotherReasonOnceTheCancellationWasRequested() {
		// Given an order whose cancellation was requested
		UUID id = storedOrderId();
		cancel(id, "\"0\"", RequestOrderCancellationRequestMother.random()).expectStatus().isOk();

		// When it is requested again with another reason, on its current version
		ProblemDetail problem = rejected(cancel(id, "\"1\"", RequestOrderCancellationRequestMother.other()),
				HttpStatus.CONFLICT);

		// Then the status of the order does not allow it
		assertProblem(OrderProblemDetailMother.cancellationNotAllowed("CANCELLATION_REQUESTED", cancelPath(id)),
				problem);
	}

	@ParameterizedTest
	@EnumSource(names = { "PENDING", "REJECTED" })
	void rejectsAnOrderThatIsNotConfirmed(OrderStatus status) {
		// Given an order that is still being processed or was rejected
		UUID id = storedOrderId(status);
		Order original = stored(id);
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		// When its cancellation is requested
		ProblemDetail problem = rejected(cancel(id, "\"0\"", RequestOrderCancellationRequestMother.random()),
				HttpStatus.CONFLICT);

		// Then the status of the order does not allow it
		assertProblem(OrderProblemDetailMother.cancellationNotAllowed(status.name(), cancelPath(id)), problem);

		// And the order is not changed, and no event is published
		assertSameState(original, stored(id));
		assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
	}

	@ParameterizedTest
	@MethodSource("invalidReasons")
	void rejectsAnInvalidReasonNamingIt(String reason, String expectedCode, String expectedDetail) {
		// Given a confirmed order
		UUID id = storedOrderId();

		// When its cancellation is requested with a missing or invalid reason
		ProblemDetail problem = rejected(cancel(id, "\"0\"", RequestOrderCancellationRequestMother.withReason(reason)),
				HttpStatus.BAD_REQUEST);

		// Then the domain rejects it, naming the reason, and the order is not changed
		assertProblem(ProblemDetailMother.ofField(HttpStatus.BAD_REQUEST, expectedCode, "cancellationReason",
				expectedDetail, cancelPath(id)), problem);
		assertStillIn(OrderStatus.CONFIRMED, stored(id));
	}

	static Stream<Arguments> invalidReasons() {
		return Stream.of(
				arguments(named("no reason", null),
						"value.required", "cancellationReason must not be null"),
				arguments(named("a blank reason", "   "),
						"value.blank", "cancellationReason must not be blank"),
				arguments(named("a too long reason", "a".repeat(2001)),
						"value.too-long", "cancellationReason must have at most 2000 characters, but had 2001"));
	}

	@Test
	void rejectsAVersionThatIsNotTheCurrentOne() {
		// Given a confirmed order, and a client that sends a version other than the stored one
		UUID id = storedOrderId();

		// When its cancellation is requested
		ProblemDetail problem = rejected(cancel(id, "\"5\"", RequestOrderCancellationRequestMother.random()),
				HttpStatus.PRECONDITION_FAILED);

		// Then it is rejected as a version conflict, and the order is not changed
		assertProblem(ProblemDetailMother.versionConflict(cancelPath(id)), problem);
		assertStillIn(OrderStatus.CONFIRMED, stored(id));
	}

	@Test
	void requiresIfMatch() {
		// Given a confirmed order
		UUID id = storedOrderId();

		// When its cancellation is requested without If-Match
		ProblemDetail problem = rejected(cancel(id, null, RequestOrderCancellationRequestMother.random()),
				HttpStatus.PRECONDITION_REQUIRED);

		// Then it is rejected, naming the header, and the order is not changed
		assertProblem(ProblemDetailMother.ifMatchRequired(cancelPath(id)), problem);
		assertStillIn(OrderStatus.CONFIRMED, stored(id));
	}

	@Test
	void rejectsAnIfMatchThatIsNotTheETagOfAVersion() {
		// Given a confirmed order
		UUID id = storedOrderId();

		// When its cancellation is requested with a weak ETag
		ProblemDetail problem = rejected(cancel(id, "W/\"0\"", RequestOrderCancellationRequestMother.random()),
				HttpStatus.BAD_REQUEST);

		// Then it is rejected, naming the header, and the order is not changed
		assertProblem(ProblemDetailMother.invalidIfMatch("W/\"0\"", cancelPath(id)), problem);
		assertStillIn(OrderStatus.CONFIRMED, stored(id));
	}

	@Test
	void rejectsAnOrderThatDoesNotExist() {
		// Given the id of an order that does not exist
		UUID id = UUID.randomUUID();

		// When its cancellation is requested
		ProblemDetail problem = rejected(cancel(id, "\"0\"", RequestOrderCancellationRequestMother.random()),
				HttpStatus.NOT_FOUND);

		// Then it is not found, naming the order
		assertProblem(OrderProblemDetailMother.notFound(id, cancelPath(id)), problem);
	}

	@Test
	void rejectsAnIdThatIsNotOfVersion4NamingTheVariableOfThePath() {
		// Given a UUID that is not of version 4, as the ids of orders are
		UUID id = IdMother.nonVersion4Value();

		// When the cancellation of the order with that id is requested
		ProblemDetail problem = rejected(cancel(id, "\"0\"", RequestOrderCancellationRequestMother.random()),
				HttpStatus.BAD_REQUEST);

		// Then it is rejected, naming the variable of the path
		assertProblem(OrderProblemDetailMother.idNotVersion4(id, cancelPath(id)), problem);
	}

	private ResponseSpec cancel(UUID id, String ifMatch, RequestOrderCancellationRequest request) {
		RequestBodySpec spec = client.post()
				.uri(cancelPath(id))
				.contentType(MediaType.APPLICATION_JSON);
		if (ifMatch != null) {
			spec.header("If-Match", ifMatch);
		}
		return spec.body(request).exchange();
	}

	private static ProblemDetail rejected(ResponseSpec response, HttpStatus status) {
		return response
				.expectStatus().isEqualTo(status)
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody(ProblemDetail.class)
				.returnResult()
				.getResponseBody();
	}

	private static String cancelPath(UUID id) {
		return ORDERS + "/" + id + "/cancel";
	}

	/** Stores a new confirmed order, at version 0. */
	private UUID storedOrderId() {
		return storedOrderId(OrderStatus.CONFIRMED);
	}

	/** Stores a new order in the given status, at version 0. */
	private UUID storedOrderId(OrderStatus status) {
		Order order = OrderMother.withStatus(OrderMother.random(), status);
		return orderRepository.save(OrderMother.withVersion(order, null)).id().value();
	}

	private Order stored(UUID id) {
		return orderQueryRepository.findById(OrderId.of(id)).orElseThrow();
	}

}
