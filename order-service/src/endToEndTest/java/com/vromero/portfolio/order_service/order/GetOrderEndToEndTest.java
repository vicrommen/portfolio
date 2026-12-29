package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertRepresents;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertProblem;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;

import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.AbstractEndToEndTest;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.OrderProblemDetailMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Use case: a client gets an order, {@code GET /api/v1/orders/{id}} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the order answered with its ETag, the {@code 304} of a client
 * that already has its current version, and an order that does not exist.
 */
class GetOrderEndToEndTest extends AbstractEndToEndTest {

	private static final String ORDERS = "/api/v1/orders";

	/** Stores the orders that the tests start from. */
	@Autowired
	private OrderRepository orderRepository;

	@Test
	void answersTheOrderWithItsETag() {
		// Given a stored order
		Order stored = storedOrder();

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
	}

	@Test
	void answersNotModifiedWhenTheClientHasTheCurrentVersion() {
		// Given a stored order, already read by the client with its ETag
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
		// Given a stored order, and a client that read another version of it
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

	/** Stores a new pending order, at version 0. */
	private Order storedOrder() {
		return orderRepository.save(OrderMother.withVersion(OrderMother.random(), null));
	}

}
