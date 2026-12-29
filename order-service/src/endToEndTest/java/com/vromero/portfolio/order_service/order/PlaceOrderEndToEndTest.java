package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertNotSameOrder;
import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertRepresents;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertStoredAsPlaced;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderLinesAssertions.assertContainsExactly;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertPublishedAsPlaced;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother.withProductId;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother.withQuantity;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother.withLine;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother.withLines;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother.withoutShippingAddress;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother.withShippingAddress;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withCity;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withCountry;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withLine1;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withLine2;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withPostalCode;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother.withRegion;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.LocationAssertions.assertPointsTo;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertProblem;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.github.tomakehurst.wiremock.http.Fault;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.OrderProblemDetailMother;
import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.order_service.utils.mothers.order.ProductIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLineMother;
import com.vromero.portfolio.order_service.utils.mothers.order.place.CatalogProductMother;
import com.vromero.portfolio.order_service.AbstractEndToEndTest;
import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.place.PlaceOrderRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CustomerIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.security.AccessTokenMother;

/**
 * Use case: a customer places an order, {@code POST /api/v1/orders} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the order that is stored and answered, the event it publishes
 * through the outbox, what it asks the catalog for and what it answers when the catalog fails, and every
 * part of the request that the domain rejects, with its complete error response. Also the business metrics it records (ADR-0108). The valid request has two lines and
 * a Spanish address with every part; each rejected request changes one value of it.
 */
class PlaceOrderEndToEndTest extends AbstractEndToEndTest {

	private static final String ORDERS = "/api/v1/orders";

	private static final UUID NOT_VERSION_4 = UUID.fromString("c232ab00-9414-11ec-b3c8-9f6bdeced846");

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	/** Where the business metrics are recorded. */
	@Autowired
	private MeterRegistry meterRegistry;

	@Test
	void storesTheOrderAndAnswersItWithItsLocationAndETag() {
		// Given a customer authenticated with an access token
		CustomerId customerId = CustomerIdMother.random();
		String accessToken = AccessTokenMother.ofUser(AUDIENCE, customerId.value());

		// And the request of an order with two lines, of products that the catalog has available with their
		// names and prices, shipped to an address with every part
		OrderLines lines = OrderLinesMother.random();
		CATALOG.answerProductsOf(lines);
		Address shippingAddress = AddressMother.inSpain();

		// When it is placed
		EntityExchangeResult<OrderResponse> result = place(PlaceOrderRequestMother.from(lines, shippingAddress),
				accessToken)
				.expectStatus().isCreated()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(OrderResponse.class)
				.returnResult();

		// Then it is stored as a new pending order of the subject of the token, with the
		// products and quantities of the request, at the prices of the catalog, and its address
		OrderResponse response = result.getResponseBody();
		Order stored = orderQueryRepository.findById(OrderId.of(response.id())).orElseThrow();
		assertStoredAsPlaced(customerId, lines, shippingAddress, stored);

		// And the response is the stored order, and points to it
		assertRepresents(stored, response);
		assertPointsTo(ORDERS + "/" + stored.id(), result.getResponseHeaders().getLocation());

		// And the event of the order having been placed is stored in the outbox, to be published
		assertPublishedAsPlaced(stored, outboxEventReader.findByAggregateId(stored.id().value()));
	}

	@Test
	void recordsTheAmountAndTheUnitsOfThePlacedOrder() {
		// Given the orders in euros already recorded, and the request of an order of two products
		long orders = ordersInEuros();
		double amount = amountInEuros();
		OrderLines lines = OrderLinesMother.random();
		CATALOG.answerProductsOf(lines);

		// When it is placed
		OrderResponse response = placed(PlaceOrderRequestMother.from(lines, AddressMother.inSpain()));

		// Then one more order is recorded, with its total
		Order stored = orderQueryRepository.findById(OrderId.of(response.id())).orElseThrow();
		assertThat(ordersInEuros()).isEqualTo(orders + 1);
		assertThat(amountInEuros() - amount).isCloseTo(stored.total().amount().doubleValue(), within(0.001));

		// And so are the units of each product, which no other order has
		for (OrderLine line : lines.value()) {
			Counter units = meterRegistry.get("orders.placed.product.units")
					.tag("product.id", line.productId().value().toString())
					.counter();
			assertThat(units.count()).isEqualTo(line.quantity().value().doubleValue());
		}
	}

	@Test
	void placesANewOrderOnEveryRequest() {
		// Given a request that has already placed an order
		OrderLines lines = OrderLinesMother.random();
		CATALOG.answerProductsOf(lines);
		PlaceOrderRequest request = PlaceOrderRequestMother.from(lines, AddressMother.inSpain());
		OrderResponse first = placed(request);

		// When it is sent again
		OrderResponse second = placed(request);

		// Then another order is placed: placing is not idempotent
		assertNotSameOrder(first, second);
	}

	@Test
	void mergesTheLinesThatRepeatAProduct() {
		// Given the request of an order that repeats its only product, with 3 and 2 units
		OrderLine line = OrderLineMother.withQuantity(OrderLineMother.random(), QuantityMother.of(3));
		CATALOG.answerProductsOf(OrderLinesMother.of(line));
		PlaceOrderRequest request = withLines(validRequest(), List.of(PlaceOrderLineRequestMother.from(line),
				withQuantity(PlaceOrderLineRequestMother.from(line), 2)));

		// When it is placed
		OrderResponse response = placed(request);

		// Then the order has a single line, with the 5 units
		Order stored = orderQueryRepository.findById(OrderId.of(response.id())).orElseThrow();
		assertContainsExactly(List.of(OrderLineMother.withQuantity(line, QuantityMother.of(5))), stored.lines());
	}

	@Test
	void asksTheCatalogOnceForAllTheProductsOnBehalfOfTheUserAndInTheSameTrace() {
		// Given a customer, and the request of an order with the most products allowed, inside a trace
		String accessToken = AccessTokenMother.random(AUDIENCE);
		String traceId = "4bf92f3577b34da6a3ce929d0e0e4736";
		OrderLines lines = OrderLinesMother.ofProducts(100);
		CATALOG.answerProductsOf(lines);

		// When it is placed
		client.post()
				.uri(ORDERS)
				.headers(headers -> headers.setBearerAuth(accessToken))
				.header("traceparent", "00-" + traceId + "-00f067aa0ba902b7-01")
				.contentType(MediaType.APPLICATION_JSON)
				.body(PlaceOrderRequestMother.from(lines, AddressMother.inSpain()))
				.exchange()
				.expectStatus().isCreated();

		// Then the catalog received a single request, for every product, with the token of the customer and
		// the trace of the request
		assertThat(CATALOG.requests()).singleElement().satisfies(request -> {
			assertThat(request.queryParameter("id[in]").values()).containsExactlyInAnyOrderElementsOf(
					lines.value().stream().map(line -> line.productId().toString()).toList());
			assertThat(request.queryParameter("size").values()).containsExactly("100");
			assertThat(request.getHeader("Authorization")).isEqualTo("Bearer " + accessToken);
			assertThat(request.getHeader("traceparent")).startsWith("00-" + traceId + "-");
		});
	}

	@Test
	void rejectsAnOrderWithProductsThatAreNotAvailableNamingAllOfThem() {
		// Given the request of an order with three products, of which the catalog only has the second one
		OrderLines lines = OrderLinesMother.ofProducts(3);
		CATALOG.answerProductsOf(OrderLinesMother.of(lines.value().get(1)));
		CustomerId customerId = CustomerIdMother.random();

		// When it is placed
		ProblemDetail problem = rejected(place(PlaceOrderRequestMother.from(lines, AddressMother.inSpain()),
				AccessTokenMother.ofUser(AUDIENCE, customerId.value())), HttpStatus.CONFLICT);

		// Then it is rejected, naming the other two, and no order is placed
		assertProblem(OrderProblemDetailMother.productsNotAvailable(lines.value().get(0).productId().value(),
				lines.value().get(2).productId().value()), problem);
		assertNothingPlacedBy(customerId);
	}

	@Test
	void rejectsProductsWithPricesInDifferentCurrencies() {
		// Given the request of an order of two products, whose prices the catalog has in euros and in yen
		OrderLine inEuros = OrderLineMother.random();
		OrderLine inYen = OrderLineMother.withUnitPrice(OrderLineMother.random(), PriceMother.inYen("5000"));
		CATALOG.answerProducts(CatalogProductMother.from(inEuros), CatalogProductMother.from(inYen));
		PlaceOrderRequest request = withLines(validRequest(), List.of(PlaceOrderLineRequestMother.from(inEuros),
				PlaceOrderLineRequestMother.from(inYen)));

		// When it is placed
		ProblemDetail problem = rejected(place(request), HttpStatus.BAD_REQUEST);

		// Then it is rejected: an order has a single currency
		assertProblem(ProblemDetailMother.invalidValue("value.currency-mismatch", "lines",
				"lines must be in EUR, but was in JPY", ORDERS), problem);
	}

	@ParameterizedTest
	@MethodSource("temporaryFailures")
	void asksToRetryLaterWhenTheCatalogCannotAnswer(Runnable failure) {
		// Given a catalog that cannot answer now
		failure.run();
		CustomerId customerId = CustomerIdMother.random();

		// When an order is placed
		ProblemDetail problem = rejected(place(validRequest(),
				AccessTokenMother.ofUser(AUDIENCE, customerId.value())), HttpStatus.SERVICE_UNAVAILABLE);

		// Then it is answered that it can be retried, and no order is placed
		assertProblem(OrderProblemDetailMother.catalogUnavailable(), problem);
		assertNothingPlacedBy(customerId);
	}

	static Stream<Arguments> temporaryFailures() {
		return Stream.of(
				failure("it fails", () -> CATALOG.failWith(500)),
				failure("it is unavailable", () -> CATALOG.failWith(503)),
				failure("the connection is cut without an answer",
						() -> CATALOG.failWith(Fault.CONNECTION_RESET_BY_PEER)),
				failure("the connection is cut halfway the answer",
						() -> CATALOG.failWith(Fault.MALFORMED_RESPONSE_CHUNK)),
				failure("it does not answer in time",
						() -> CATALOG.answerLate(OrderLinesMother.random(), Duration.ofSeconds(8))),
				failure("it does not finish its answer in time",
						() -> CATALOG.answerSlowly(OrderLinesMother.random(), Duration.ofSeconds(8))));
	}

	@ParameterizedTest
	@MethodSource("failuresGoneAtOnce")
	void placesTheOrderWhenTheCatalogAnswersTheSecondTry(Consumer<OrderLines> failure) {
		// Given a catalog that only fails the first time, and the request of an order inside a trace
		OrderLines lines = OrderLinesMother.random();
		failure.accept(lines);
		String accessToken = AccessTokenMother.random(AUDIENCE);
		String traceId = "4bf92f3577b34da6a3ce929d0e0e4736";

		// When it is placed
		client.post()
				.uri(ORDERS)
				.headers(headers -> headers.setBearerAuth(accessToken))
				.header("traceparent", "00-" + traceId + "-00f067aa0ba902b7-01")
				.contentType(MediaType.APPLICATION_JSON)
				.body(PlaceOrderRequestMother.from(lines, AddressMother.inSpain()))
				.exchange()
				.expectStatus().isCreated();

		// Then the catalog was called twice, both with the token of the customer and the trace of the request
		assertThat(CATALOG.requests()).hasSize(2).allSatisfy(request -> {
			assertThat(request.getHeader("Authorization")).isEqualTo("Bearer " + accessToken);
			assertThat(request.getHeader("traceparent")).startsWith("00-" + traceId + "-");
		});
	}

	static Stream<Arguments> failuresGoneAtOnce() {
		Consumer<OrderLines> fails = lines -> CATALOG.failOnceWith(503, lines);
		Consumer<OrderLines> isLate = lines -> CATALOG.answerLateOnce(lines, Duration.ofSeconds(8));
		return Stream.of(arguments(named("it fails", fails)), arguments(named("it does not answer in time", isLate)));
	}

	@Test
	void doesNotKeepTheCustomerWaitingForASlowCatalog() {
		// Given a catalog that takes 8 seconds to answer
		CATALOG.answerLate(OrderLinesMother.random(), Duration.ofSeconds(8));

		// When an order is placed
		Instant start = Instant.now();
		rejected(place(validRequest()), HttpStatus.SERVICE_UNAVAILABLE);

		// Then it is answered long before the catalog does
		assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(4));
	}

	@Test
	void stopsCallingACatalogThatKeepsFailingUntilItIsTriedAgain() {
		// Given a catalog that has failed ten times in a row: five orders, with two tries each
		CATALOG.failWith(503);
		placeRepeatedly(5, HttpStatus.SERVICE_UNAVAILABLE);
		assertThat(CATALOG.requests()).hasSize(10);

		// When an order is placed, although the catalog has already recovered
		OrderLines lines = OrderLinesMother.random();
		CATALOG.reset();
		CATALOG.answerProductsOf(lines);
		PlaceOrderRequest request = PlaceOrderRequestMother.from(lines, AddressMother.inSpain());
		ProblemDetail problem = rejected(place(request), HttpStatus.SERVICE_UNAVAILABLE);

		// Then it is answered that it can be retried, without calling the catalog
		assertProblem(OrderProblemDetailMother.catalogUnavailable(), problem);
		assertThat(CATALOG.requests()).isEmpty();

		// And once the wait is over, the catalog is called again and orders are placed
		circuitBreakers.circuitBreaker("find-available-products").transitionToHalfOpenState();
		placed(request);
		assertThat(CATALOG.requests()).hasSize(1);
	}

	@Test
	void keepsCallingACatalogThatRejectsTheRequests() {
		// Given a catalog that has rejected ten requests in a row, which is a bug, not a temporary failure
		CATALOG.failWith(400);
		placeRepeatedly(10, HttpStatus.INTERNAL_SERVER_ERROR);
		assertThat(CATALOG.requests()).hasSize(10);

		// When an order is placed with a request that it accepts
		OrderLines lines = OrderLinesMother.random();
		CATALOG.answerProductsOf(lines);

		// Then the catalog is called and the order is placed
		placed(PlaceOrderRequestMother.from(lines, AddressMother.inSpain()));
	}

	@ParameterizedTest
	@MethodSource("misunderstandings")
	void answersAnUnexpectedErrorWhenItDoesNotUnderstandTheCatalog(Runnable failure) {
		// Given a catalog that rejects the request, or whose answer is not the agreed one
		failure.run();
		CustomerId customerId = CustomerIdMother.random();

		// When an order is placed
		ProblemDetail problem = rejected(place(validRequest(),
				AccessTokenMother.ofUser(AUDIENCE, customerId.value())), HttpStatus.INTERNAL_SERVER_ERROR);

		// Then it is an error of the services, not of the client, which does not expose its cause, and no
		// order is placed
		assertProblem(ProblemDetailMother.of(HttpStatus.INTERNAL_SERVER_ERROR, "server.internal-error",
				"An unexpected error occurred", ORDERS), problem);
		assertNothingPlacedBy(customerId);
	}

	static Stream<Arguments> misunderstandings() {
		return Stream.of(
				failure("it rejects the request", () -> CATALOG.failWith(400)),
				failure("it rejects the access token", () -> CATALOG.failWith(401)),
				failure("its answer is not JSON", () -> CATALOG.answerBody("not JSON")),
				failure("a product has no name", () -> CATALOG.answerBody("""
						{"items": [{"id": "%s", "price": {"amount": "1.00", "currency": "EUR"}}]}
						""".formatted(ProductIdMother.random()))));
	}

	@ParameterizedTest
	@MethodSource("invalidRequests")
	void rejectsAnInvalidValueNamingIt(PlaceOrderRequest request, String expectedCode, String expectedField,
			String expectedDetail) {
		// Given a request with a missing or invalid value
		// When it is placed
		ProblemDetail problem = place(request)
				.expectStatus().isBadRequest()
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody(ProblemDetail.class)
				.returnResult()
				.getResponseBody();

		// Then the domain rejects it, naming the value, before asking the catalog for anything
		assertThat(CATALOG.requests()).isEmpty();
		assertProblem(ProblemDetailMother.ofField(HttpStatus.BAD_REQUEST, expectedCode, expectedField, expectedDetail,
				ORDERS), problem);
	}

	static Stream<Arguments> invalidRequests() {
		PlaceOrderRequest valid = validRequest();
		return Stream.of(
				// Lines
				invalid("no lines", withLines(valid, null),
						"value.required", "lines", "lines must not be null"),
				invalid("empty lines", withLines(valid, List.of()),
						"value.empty", "lines", "lines must not be empty"),
				invalid("a null line", withLine(valid, 1, line -> null),
						"value.required", "lines[1]", "lines[1] must not be null"),
				invalid("more than 100 different products",
						PlaceOrderRequestMother.from(OrderLinesMother.ofProducts(101), AddressMother.inSpain()),
						"value.too-many-products", "lines", "lines must have at most 100 different products, but had 101: remove some of them, or split the order into several"),
				// Product
				invalid("no product id", withLine(valid, 0, line -> withProductId(line, null)),
						"value.required", "lines[0].productId", "lines[0].productId must not be null"),
				invalid("a product id that is not of version 4",
						withLine(valid, 0, line -> withProductId(line, NOT_VERSION_4)),
						"value.invalid-uuid", "lines[0].productId", "lines[0].productId must be a version 4 UUID, but was version 1: " + NOT_VERSION_4),
				// Quantity
				invalid("no quantity", withLine(valid, 0, line -> withQuantity(line, null)),
						"value.required", "lines[0].quantity", "lines[0].quantity must not be null"),
				invalid("zero units", withLine(valid, 0, line -> withQuantity(line, 0)),
						"value.too-small", "lines[0].quantity", "lines[0].quantity must be at least 1, but was 0"),
				invalid("negative units", withLine(valid, 0, line -> withQuantity(line, -3)),
						"value.too-small", "lines[0].quantity", "lines[0].quantity must be at least 1, but was -3"),
				invalid("zero units in the second line", withLine(valid, 1, line -> withQuantity(line, 0)),
						"value.too-small", "lines[1].quantity", "lines[1].quantity must be at least 1, but was 0"),
				// Shipping address
				invalid("no shipping address", withoutShippingAddress(valid),
						"value.required", "shippingAddress.line1", "shippingAddress.line1 must not be null"),
				invalid("no first address line", withShippingAddress(valid, address -> withLine1(address, null)),
						"value.required", "shippingAddress.line1", "shippingAddress.line1 must not be null"),
				invalid("a blank first address line", withShippingAddress(valid, address -> withLine1(address, "   ")),
						"value.blank", "shippingAddress.line1", "shippingAddress.line1 must not be blank"),
				invalid("a too long second address line",
						withShippingAddress(valid, address -> withLine2(address, "a".repeat(256))),
						"value.too-long", "shippingAddress.line2", "shippingAddress.line2 must have at most 255 characters, but had 256"),
				invalid("no city", withShippingAddress(valid, address -> withCity(address, null)),
						"value.required", "shippingAddress.city", "shippingAddress.city must not be null"),
				invalid("a blank city", withShippingAddress(valid, address -> withCity(address, "   ")),
						"value.blank", "shippingAddress.city", "shippingAddress.city must not be blank"),
				invalid("a blank region", withShippingAddress(valid, address -> withRegion(address, "   ")),
						"value.blank", "shippingAddress.region", "shippingAddress.region must not be blank"),
				invalid("no postal code", withShippingAddress(valid, address -> withPostalCode(address, null)),
						"value.required", "shippingAddress.postalCode", "shippingAddress.postalCode must not be null"),
				invalid("a postal code of another country",
						withShippingAddress(valid, address -> withPostalCode(address, "1234")),
						"value.invalid-postal-code", "shippingAddress.postalCode", "shippingAddress.postalCode is not valid for ES: 1234"),
				invalid("no country", withShippingAddress(valid, address -> withCountry(address, null)),
						"value.required", "shippingAddress.country", "shippingAddress.country must not be null"),
				invalid("an unsupported country", withShippingAddress(valid, address -> withCountry(address, "DE")),
						"value.unsupported-country", "shippingAddress.country", "shippingAddress.country is not supported for shipping: DE"));
	}

	/** No order of the customer is stored, as the API tells. */
	private void assertNothingPlacedBy(CustomerId customerId) {
		PageResponse<OrderResponse> orders = client.get()
				.uri(ORDERS + "?customerId[eq]={customerId}", customerId.value())
				.exchange()
				.expectStatus().isOk()
				.expectBody(new ParameterizedTypeReference<PageResponse<OrderResponse>>() {
				})
				.returnResult()
				.getResponseBody();
		assertThat(orders.items()).isEmpty();
	}

	private static ProblemDetail rejected(ResponseSpec response, HttpStatus status) {
		return response
				.expectStatus().isEqualTo(status)
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody(ProblemDetail.class)
				.returnResult()
				.getResponseBody();
	}

	private void placeRepeatedly(int times, HttpStatus expected) {
		for (int i = 0; i < times; i++) {
			rejected(place(validRequest()), expected);
		}
	}

	private static Arguments failure(String scenario, Runnable failure) {
		return arguments(named(scenario, failure));
	}

	/** A request that the domain accepts, of products that the catalog does not have. */
	private static PlaceOrderRequest validRequest() {
		return PlaceOrderRequestMother.from(OrderLinesMother.random(), AddressMother.inSpain());
	}

	/** Places the order as the new user of the test. */
	private ResponseSpec place(PlaceOrderRequest request) {
		return client.post()
				.uri(ORDERS)
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.exchange();
	}

	/** Places the order as the user of the given access token. */
	private ResponseSpec place(PlaceOrderRequest request, String accessToken) {
		return client.post()
				.uri(ORDERS)
				.headers(headers -> headers.setBearerAuth(accessToken))
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.exchange();
	}

	private OrderResponse placed(PlaceOrderRequest request) {
		return place(request).expectStatus().isCreated().expectBody(OrderResponse.class)
				.returnResult().getResponseBody();
	}

	private static Arguments invalid(String scenario, PlaceOrderRequest request, String code, String field,
			String detail) {
		return arguments(named(scenario, request), code, field, detail);
	}

	/** The orders in euros recorded so far. */
	private long ordersInEuros() {
		DistributionSummary amounts = amountsInEuros();
		return amounts == null ? 0 : amounts.count();
	}

	/** The sum of the totals of the orders in euros recorded so far. */
	private double amountInEuros() {
		DistributionSummary amounts = amountsInEuros();
		return amounts == null ? 0 : amounts.totalAmount();
	}

	/** The totals of the orders in euros, or {@code null} if none has been recorded yet. */
	private DistributionSummary amountsInEuros() {
		return meterRegistry.find("orders.placed.amount").tag("currency", "EUR").summary();
	}

}
