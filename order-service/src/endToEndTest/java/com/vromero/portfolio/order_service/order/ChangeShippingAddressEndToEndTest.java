package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.AddressResponseAssertions.assertRepresents;
import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.ShippingAddressRequestAssertions.assertApplied;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertPublishedAsShippingAddressChanged;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withCity;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withCountry;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withLine1;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withLine2;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withPostalCode;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withRegion;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertProblem;
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertNothingPublished;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static com.vromero.portfolio.shared_kernel.utils.assertions.metrics.UseCaseMetricsAssertions.assertRecordedOnce;
import static com.vromero.portfolio.shared_kernel.utils.assertions.metrics.PublishedEventMetricsAssertions.assertCountedOnce;
import static com.vromero.portfolio.shared_kernel.utils.assertions.metrics.PublishedEventMetricsAssertions.assertNothingCounted;

import java.util.List;
import java.util.stream.Stream;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient.RequestBodySpec;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.order_service.AbstractEndToEndTest;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.OrderProblemDetailMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.requestcancellation.RequestOrderCancellationRequestMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Use case: a customer changes the shipping address of an order,
 * {@code PATCH /api/v1/orders/{id}/shipping-address} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the order answered with its new ETag and read back with the
 * new address, repeated requests, every rejected part of the address, a status that does not allow
 * it, and the errors of {@code If-Match} and of the order. Every order is placed with a Spanish
 * address with every part.
 */
class ChangeShippingAddressEndToEndTest extends AbstractEndToEndTest {

	private static final String ORDERS = "/api/v1/orders";

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Test
	void changesTheAddressAndAnswersTheOrderWithItsNewETag() {
		// Given a pending order, read by the client with its ETag, and a new address in another country
		UUID id = placedOrderId(AddressMother.inSpain());
		ShippingAddressRequest request = ShippingAddressRequestMother.from(AddressMother.inFrance());
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);
		long succeeded = useCaseMetrics.succeeded("ChangeShippingAddress");
		double changed = publishedEventMetrics.counted("ShippingAddressChanged");

		// When its shipping address is changed
		OrderResponse response = change(id, "\"0\"", request)
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", "\"1\"")
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();

		// Then the response is the stored order
		Order stored = orderQueryRepository.findById(OrderId.of(id)).orElseThrow();
		OrderResponseAssertions.assertRepresents(stored, response);

		// And the event of its shipping address having changed is stored in the outbox, to be published
		assertPublishedAsShippingAddressChanged(stored, events, outboxEventReader.findByAggregateId(id));
		assertCountedOnce(changed, publishedEventMetrics.counted("ShippingAddressChanged"));

		// And the order is read back with the new address and the new ETag
		assertApplied(request, read(id, "\"1\"").shippingAddress());

		// And the use case is recorded as succeeded
		assertRecordedOnce(succeeded, useCaseMetrics.succeeded("ChangeShippingAddress"));
	}

	@Test
	void answersTheOrderUnchangedWhenTheSameAddressIsSentAgain() {
		// Given an order whose address was changed, and a client that did not get the response
		UUID id = placedOrderId(AddressMother.inSpain());
		ShippingAddressRequest request = ShippingAddressRequestMother.from(AddressMother.inFrance());
		change(id, "\"0\"", request).expectStatus().isOk();
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);
		double changed = publishedEventMetrics.counted("ShippingAddressChanged");

		// When it sends the same request again, with the ETag it read before
		OrderResponse response = change(id, "\"0\"", request)
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", "\"1\"")
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();

		// Then nothing changes: the order is answered as it is stored, with its current ETag
		OrderResponseAssertions.assertRepresents(orderQueryRepository.findById(OrderId.of(id)).orElseThrow(),
				response);

		// And no event is published
		assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
		assertNothingCounted(changed, publishedEventMetrics.counted("ShippingAddressChanged"));
	}

	@Test
	void answersTheOrderUnchangedWhenItsCurrentAddressIsSentInAStatusThatDoesNotAllowAChange() {
		// Given an order whose cancellation was requested
		Address address = AddressMother.inSpain();
		UUID id = placedOrderId(address);
		requestCancellation(id);
		List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

		// When the address it already has is sent
		change(id, "\"0\"", ShippingAddressRequestMother.from(address))
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", "\"1\"");

		// Then nothing changes: the order keeps its address and the version of its cancellation
		assertRepresents(address, read(id, "\"1\"").shippingAddress());

		// And no event is published
		assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
	}

	@Test
	void rejectsAChangeInAStatusThatDoesNotAllowIt() {
		// Given an order whose cancellation was requested
		Address address = AddressMother.inSpain();
		UUID id = placedOrderId(address);
		requestCancellation(id);
		long notAllowed = useCaseMetrics.failedWith("ChangeShippingAddress", "OrderStatusNotAllowedException");

		// When its address is changed, on its current version
		ProblemDetail problem = rejected(
				change(id, "\"1\"", ShippingAddressRequestMother.from(AddressMother.inFrance())),
				HttpStatus.CONFLICT);

		// Then the status of the order does not allow it, and the order keeps its address
		assertProblem(OrderProblemDetailMother.shippingAddressChangeNotAllowed("CANCELLATION_REQUESTED",
				shippingAddressPath(id)), problem);
		assertRepresents(address, read(id, "\"1\"").shippingAddress());

		// And the use case is recorded as failed, with its error
		assertRecordedOnce(notAllowed,
				useCaseMetrics.failedWith("ChangeShippingAddress", "OrderStatusNotAllowedException"));
	}

	@ParameterizedTest
	@MethodSource("invalidAddresses")
	void rejectsAnInvalidPartOfTheAddressNamingIt(ShippingAddressRequest request, String expectedCode,
			String expectedField, String expectedDetail) {
		// Given a pending order
		Address address = AddressMother.inSpain();
		UUID id = placedOrderId(address);

		// When its address is changed to one with a missing or invalid part
		ProblemDetail problem = rejected(change(id, "\"0\"", request), HttpStatus.BAD_REQUEST);

		// Then the domain rejects it, naming the part, and the order keeps its address
		assertProblem(ProblemDetailMother.ofField(HttpStatus.BAD_REQUEST, expectedCode, expectedField,
				expectedDetail, shippingAddressPath(id)), problem);
		assertRepresents(address, read(id, "\"0\"").shippingAddress());
	}

	static Stream<Arguments> invalidAddresses() {
		ShippingAddressRequest valid = ShippingAddressRequestMother.from(AddressMother.inSpain());
		return Stream.of(
				invalid("no first address line", withLine1(valid, null),
						"value.required", "line1", "line1 must not be null"),
				invalid("a blank first address line", withLine1(valid, "   "),
						"value.blank", "line1", "line1 must not be blank"),
				invalid("a too long second address line", withLine2(valid, "a".repeat(256)),
						"value.too-long", "line2", "line2 must have at most 255 characters, but had 256"),
				invalid("no city", withCity(valid, null),
						"value.required", "city", "city must not be null"),
				invalid("a blank city", withCity(valid, "   "),
						"value.blank", "city", "city must not be blank"),
				invalid("a blank region", withRegion(valid, "   "),
						"value.blank", "region", "region must not be blank"),
				invalid("no postal code", withPostalCode(valid, null),
						"value.required", "postalCode", "postalCode must not be null"),
				invalid("a postal code of another country", withPostalCode(valid, "1234"),
						"value.invalid-postal-code", "postalCode", "postalCode is not valid for ES: 1234"),
				invalid("no country", withCountry(valid, null),
						"value.required", "country", "country must not be null"),
				invalid("an unsupported country", withCountry(valid, "DE"),
						"value.unsupported-country", "country", "country is not supported for shipping: DE"));
	}

	private static Arguments invalid(String scenario, ShippingAddressRequest request, String code, String field,
			String detail) {
		return arguments(named(scenario, request), code, field, detail);
	}

	@Test
	void rejectsAVersionThatIsNotTheCurrentOne() {
		// Given a pending order, and a client that sends a version other than the stored one
		Address address = AddressMother.inSpain();
		UUID id = placedOrderId(address);

		// When its address is changed
		ProblemDetail problem = rejected(
				change(id, "\"5\"", ShippingAddressRequestMother.from(AddressMother.inFrance())),
				HttpStatus.PRECONDITION_FAILED);

		// Then it is rejected as a version conflict, and the order keeps its address
		assertProblem(ProblemDetailMother.versionConflict(shippingAddressPath(id)), problem);
		assertRepresents(address, read(id, "\"0\"").shippingAddress());
	}

	@Test
	void requiresIfMatch() {
		// Given a pending order
		Address address = AddressMother.inSpain();
		UUID id = placedOrderId(address);

		// When its address is changed without If-Match
		ProblemDetail problem = rejected(
				change(id, null, ShippingAddressRequestMother.from(AddressMother.inFrance())),
				HttpStatus.PRECONDITION_REQUIRED);

		// Then it is rejected, naming the header, and the order keeps its address
		assertProblem(ProblemDetailMother.ifMatchRequired(shippingAddressPath(id)), problem);
		assertRepresents(address, read(id, "\"0\"").shippingAddress());
	}

	@Test
	void rejectsAnIfMatchThatIsNotTheETagOfAVersion() {
		// Given a pending order
		Address address = AddressMother.inSpain();
		UUID id = placedOrderId(address);

		// When its address is changed with a weak ETag
		ProblemDetail problem = rejected(
				change(id, "W/\"0\"", ShippingAddressRequestMother.from(AddressMother.inFrance())),
				HttpStatus.BAD_REQUEST);

		// Then it is rejected, naming the header, and the order keeps its address
		assertProblem(ProblemDetailMother.invalidIfMatch("W/\"0\"", shippingAddressPath(id)), problem);
		assertRepresents(address, read(id, "\"0\"").shippingAddress());
	}

	@Test
	void rejectsAnOrderThatDoesNotExist() {
		// Given the id of an order that does not exist
		UUID id = UUID.randomUUID();

		// When its address is changed
		ProblemDetail problem = rejected(change(id, "\"0\"", ShippingAddressRequestMother.random()),
				HttpStatus.NOT_FOUND);

		// Then it is not found, naming the order
		assertProblem(OrderProblemDetailMother.notFound(id, shippingAddressPath(id)), problem);
	}

	@Test
	void rejectsAnIdThatIsNotOfVersion4NamingTheVariableOfThePath() {
		// Given a UUID that is not of version 4, as the ids of orders are
		UUID id = IdMother.nonVersion4Value();

		// When the address of the order with that id is changed
		ProblemDetail problem = rejected(change(id, "\"0\"", ShippingAddressRequestMother.random()),
				HttpStatus.BAD_REQUEST);

		// Then it is rejected, naming the variable of the path
		assertProblem(OrderProblemDetailMother.idNotVersion4(id, shippingAddressPath(id)), problem);
	}

	private ResponseSpec change(UUID id, String ifMatch, ShippingAddressRequest request) {
		RequestBodySpec spec = client.patch()
				.uri(shippingAddressPath(id))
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

	private static String shippingAddressPath(UUID id) {
		return ORDERS + "/" + id + "/shipping-address";
	}

	/** Places a new pending order through the API, shipped to the given address, at version 0. */
	private UUID placedOrderId(Address address) {
		OrderResponse placed = client.post()
				.uri(ORDERS)
				.contentType(MediaType.APPLICATION_JSON)
				.body(PlaceOrderRequestMother.from(OrderLinesMother.random(), address))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();
		return placed.id();
	}

	/** Requests the cancellation of an order at version 0 through the API, which takes it to version 1. */
	private void requestCancellation(UUID id) {
		client.post()
				.uri(ORDERS + "/" + id + "/cancel")
				.contentType(MediaType.APPLICATION_JSON)
				.header("If-Match", "\"0\"")
				.body(RequestOrderCancellationRequestMother.random())
				.exchange()
				.expectStatus().isOk();
	}

	/** Reads the order through the API, expecting the given ETag. */
	private OrderResponse read(UUID id, String expectedETag) {
		return client.get()
				.uri(ORDERS + "/" + id)
				.exchange()
				.expectStatus().isOk()
				.expectHeader().valueEquals("ETag", expectedETag)
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();
	}

}
