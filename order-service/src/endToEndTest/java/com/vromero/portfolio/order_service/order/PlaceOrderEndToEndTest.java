package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertNotSameOrder;
import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertRepresents;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertStoredAsPlaced;
import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertPublishedAsPlaced;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother.withAmount;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother.withCurrency;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother.withProductId;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother.withProductName;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother.withQuantity;
import static com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderLineRequestMother.withUnitPrice;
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
import static com.vromero.portfolio.shared_kernel.utils.assertions.outbox.OutboxEventAssertions.assertContinuesTrace;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static com.vromero.portfolio.shared_kernel.utils.assertions.metrics.UseCaseMetricsAssertions.assertRecordedOnce;
import static com.vromero.portfolio.shared_kernel.utils.assertions.metrics.PublishedEventMetricsAssertions.assertCountedOnce;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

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
import com.vromero.portfolio.shared_kernel.utils.mothers.tracing.TraceParentMother;

/**
 * Use case: a customer places an order, {@code POST /api/v1/orders} (ADR-0051).
 * <p>
 * Every behaviour a client can observe: the order that is stored and answered, the event it publishes
 * through the outbox, and every part of the request that the domain rejects, with its complete error
 * response. The valid request has two lines in euros and a Spanish address with every part; each
 * rejected request changes one value of it.
 */
class PlaceOrderEndToEndTest extends AbstractEndToEndTest {

	private static final String ORDERS = "/api/v1/orders";

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Autowired
	private MeterRegistry meterRegistry;

	@Test
	void storesTheOrderAndAnswersItWithItsLocationAndETag() {
		// Given a customer authenticated with an access token
		CustomerId customerId = CustomerIdMother.random();
		String accessToken = AccessTokenMother.ofUser(AUDIENCE, customerId.value());

		// And the request of an order with two lines, shipped to an address with every part
		OrderLines lines = OrderLinesMother.random();
		Address shippingAddress = AddressMother.inSpain();
		long succeeded = useCaseMetrics.succeeded("PlaceOrder");
		double placed = publishedEventMetrics.counted("OrderPlaced");

		// When it is placed
		EntityExchangeResult<OrderResponse> result = place(PlaceOrderRequestMother.from(lines, shippingAddress),
				accessToken)
				.expectStatus().isCreated()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectBody(OrderResponse.class)
				.returnResult();

		// Then it is stored as a new pending order of the subject of the token, with the lines and the
		// address of the request
		OrderResponse response = result.getResponseBody();
		Order stored = orderQueryRepository.findById(OrderId.of(response.id())).orElseThrow();
		assertStoredAsPlaced(customerId, lines, shippingAddress, stored);

		// And the response is the stored order, and points to it
		assertRepresents(stored, response);
		assertPointsTo(ORDERS + "/" + stored.id(), result.getResponseHeaders().getLocation());

		// And the event of the order having been placed is stored in the outbox, to be published
		assertPublishedAsPlaced(stored, outboxEventReader.findByAggregateId(stored.id().value()));
		assertCountedOnce(placed, publishedEventMetrics.counted("OrderPlaced"));

		// And the use case is recorded as succeeded
		assertRecordedOnce(succeeded, useCaseMetrics.succeeded("PlaceOrder"));

		// And the units of each of its products are recorded in the business metrics
		for (OrderLine line : lines.value()) {
			Counter units = meterRegistry.find("orders.placed.product.units")
					.tag("product.id", line.productId().value().toString())
					.counter();
			assertThat(units).isNotNull();
			assertThat(units.count()).isEqualTo(line.quantity().value().doubleValue());
		}
	}

	@Test
	void continuesTheTraceOfTheRequestInTheEvent() {
		// Given a request sent inside a trace of the client, with its traceparent header
		String traceParent = TraceParentMother.random();

		// When the order is placed
		OrderResponse response = client.post()
				.uri(ORDERS)
				.header("traceparent", traceParent)
				.contentType(MediaType.APPLICATION_JSON)
				.body(validRequest())
				.exchange()
				.expectStatus().isCreated()
				.expectBody(OrderResponse.class)
				.returnResult()
				.getResponseBody();

		// Then its event is stored with the trace of the request, so the services that consume it go on with it
		assertContinuesTrace(traceParent, outboxEventReader.findByAggregateId(response.id()).getFirst());
	}

	@Test
	void recordsARejectedOrderWithItsError() {
		// Given the orders already rejected for having no lines
		long rejected = useCaseMetrics.failedWith("PlaceOrder", "RequiredValueException");

		// When an order without lines is placed
		place(withLines(validRequest(), null)).expectStatus().isBadRequest();

		// Then the use case is recorded as failed, with its error
		assertRecordedOnce(rejected, useCaseMetrics.failedWith("PlaceOrder", "RequiredValueException"));
	}

	@Test
	void placesANewOrderOnEveryRequest() {
		// Given a request that has already placed an order
		PlaceOrderRequest request = validRequest();
		OrderResponse first = placed(request);

		// When it is sent again
		OrderResponse second = placed(request);

		// Then another order is placed: placing is not idempotent
		assertNotSameOrder(first, second);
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

		// Then the domain rejects it, naming the value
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
				invalid("lines in different currencies",
						withLine(valid, 1, line -> withCurrency(line, Currency.getInstance("USD"))),
						"value.currency-mismatch", "lines", "lines must be in EUR, but was in USD"),
				// Product
				invalid("no product id", withLine(valid, 0, line -> withProductId(line, null)),
						"value.required", "lines[0].productId", "lines[0].productId must not be null"),
				invalid("no product name", withLine(valid, 0, line -> withProductName(line, null)),
						"value.required", "lines[0].productName", "lines[0].productName must not be null"),
				invalid("a blank product name", withLine(valid, 0, line -> withProductName(line, "   ")),
						"value.blank", "lines[0].productName", "lines[0].productName must not be blank"),
				invalid("a product name of several lines", withLine(valid, 0, line -> withProductName(line, "a\nb")),
						"value.multi-line", "lines[0].productName", "lines[0].productName must be a single line"),
				invalid("a too long product name",
						withLine(valid, 0, line -> withProductName(line, "a".repeat(101))),
						"value.too-long", "lines[0].productName", "lines[0].productName must have at most 100 characters, but had 101"),
				// Unit price
				invalid("no unit price", withLine(valid, 0, line -> withUnitPrice(line, null)),
						"value.required", "lines[0].unitPrice.amount", "lines[0].unitPrice.amount must not be null"),
				invalid("no unit price amount", withLine(valid, 0, line -> withAmount(line, null)),
						"value.required", "lines[0].unitPrice.amount", "lines[0].unitPrice.amount must not be null"),
				invalid("no unit price currency", withLine(valid, 0, line -> withCurrency(line, null)),
						"value.required", "lines[0].unitPrice.currency", "lines[0].unitPrice.currency must not be null"),
				invalid("a negative unit price", withLine(valid, 0, line -> withAmount(line, new BigDecimal("-1"))),
						"value.negative", "lines[0].unitPrice", "lines[0].unitPrice must not be negative: -1.00"),
				invalid("a unit price with too many decimals",
						withLine(valid, 0, line -> withAmount(line, new BigDecimal("12.505"))),
						"value.too-many-decimals", "lines[0].unitPrice", "lines[0].unitPrice must have at most 2 decimals in EUR: 12.505"),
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

}
