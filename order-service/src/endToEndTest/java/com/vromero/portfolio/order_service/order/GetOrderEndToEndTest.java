package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertRepresents;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertProblem;
import static com.vromero.portfolio.shared_kernel.utils.assertions.metrics.UseCaseMetricsAssertions.assertRecordedOnce;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;

import com.vromero.portfolio.order_service.AbstractEndToEndTest;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.OrderProblemDetailMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Use case: a client gets an order, {@code GET /api/v1/orders/{id}} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the order answered with its ETag, the {@code 304} of a client
 * that already has its current version, and an order that does not exist.
 */
class GetOrderEndToEndTest extends AbstractEndToEndTest {

	private static final String ORDERS = "/api/v1/orders";

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Test
	void answersTheOrderWithItsETag() {
		// Given a placed order
		Order stored = storedOrder();
		long succeeded = useCaseMetrics.succeeded("GetOrder");

		// When it is requested
		OrderResponse response = client.get()
				.uri(ORDERS + "/" + stored.id())
				.exchange()
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();

		// Then the response is the stored order
		assertRepresents(stored, response);

		// And the use case is recorded as succeeded
		assertRecordedOnce(succeeded, useCaseMetrics.succeeded("GetOrder"));
	}

	@Test
	void answersNotModifiedWhenTheClientHasTheCurrentVersion() {
		// Given a placed order, already read by the client with its ETag
		Order stored = storedOrder();

		// When it is requested again with that ETag
		// Then it is answered as not modified, with its ETag and without a body
		client.get()
				.uri(ORDERS + "/" + stored.id())
				.header("If-None-Match", "\"0\"")
				.exchange()
				.expectStatus().isNotModified()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectBody().isEmpty();
	}

	@Test
	void answersTheOrderWhenTheClientHasAnOutdatedVersion() {
		// Given a placed order, and a client that read another version of it
		Order stored = storedOrder();

		// When it is requested with the ETag of that version
		OrderResponse response = client.get()
				.uri(ORDERS + "/" + stored.id())
				.header("If-None-Match", "\"7\"")
				.exchange()
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();

		// Then the current order is answered
		assertRepresents(stored, response);
	}

	@Test
	void rejectsAnOrderThatDoesNotExist() {
		// Given the id of an order that does not exist
		UUID id = UUID.randomUUID();
		long notFound = useCaseMetrics.failedWith("GetOrder", "OrderNotFoundException");

		// When it is requested
		ProblemDetail problem = client.get()
				.uri(ORDERS + "/" + id)
				.exchange()
				.expectStatus().isNotFound()
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody(ProblemDetail.class)
				.returnResult()
				.getResponseBody();

		// Then it is not found, naming the order
		assertProblem(OrderProblemDetailMother.notFound(id, ORDERS + "/" + id), problem);

		// And the use case is recorded as failed, with its error
		assertRecordedOnce(notFound, useCaseMetrics.failedWith("GetOrder", "OrderNotFoundException"));
	}

	@Test
	void rejectsAnIdThatIsNotOfVersion4NamingTheVariableOfThePath() {
		// Given a UUID that is not of version 4, as the ids of orders are
		UUID id = IdMother.nonVersion4Value();

		// When the order is requested with it
		ProblemDetail problem = client.get()
				.uri(ORDERS + "/" + id)
				.exchange()
				.expectStatus().isBadRequest()
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody(ProblemDetail.class)
				.returnResult()
				.getResponseBody();

		// Then it is rejected, naming the variable of the path
		assertProblem(OrderProblemDetailMother.idNotVersion4(id, ORDERS + "/" + id), problem);
	}

	/** Places a new order through the API and reads it back, as it is stored. */
	private Order storedOrder() {
		OrderResponse placed = client.post()
				.uri(ORDERS)
				.contentType(MediaType.APPLICATION_JSON)
				.body(PlaceOrderRequestMother.random())
				.exchange()
				.expectStatus().isCreated()
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();
		return orderQueryRepository.findById(OrderId.of(placed.id())).orElseThrow();
	}

}
