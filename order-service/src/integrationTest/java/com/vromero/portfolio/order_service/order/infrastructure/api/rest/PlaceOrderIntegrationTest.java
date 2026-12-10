package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertStoredAsPlaced;
import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertRepresents;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertFieldProblem;
import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.ProblemDetailAssertions.assertProblem;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Currency;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.vromero.portfolio.order_service.AbstractIntegrationTest;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.PlaceOrderLineRequestMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.PlaceOrderRequestMother;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.ShippingAddressRequestMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

/**
 * Places orders through the REST API, from the HTTP request to the database: the order that is
 * stored and answered, and the rejected requests with their error responses.
 * <p>
 * The rules of each value object are tested by its unit tests. Here every part of the request is
 * rejected at least once, to check that it reaches its value object and that the error names it.
 */
@AutoConfigureRestTestClient
class PlaceOrderIntegrationTest extends AbstractIntegrationTest {

	private static final String ORDERS = "/api/v1/orders";

	private static final Currency EUR = Currency.getInstance("EUR");
	private static final Currency USD = Currency.getInstance("USD");

	@Autowired
	private RestTestClient client;

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Test
	void storesTheOrderAndAnswersItWithItsLocationAndETag() {
		// Given the request of an order with two lines, shipped to an address with every part
		OrderLines lines = OrderLinesMother.random();
		Address shippingAddress = AddressMother.inSpain();
		PlaceOrderRequest request = PlaceOrderRequestMother.from(lines, shippingAddress);

		// When it is placed
		EntityExchangeResult<OrderResponse> result = client.post()
				.uri(ORDERS)
				.body(request)
				.exchange()
				.expectStatus().isCreated()
				.expectHeader().valueEquals("ETag", "\"0\"")
				.expectBody(OrderResponse.class)
				.returnResult();

		// Then it is stored as a new pending order, with the lines and the address of the request
		OrderResponse response = result.getResponseBody();
		Order stored = orderQueryRepository.findById(OrderId.of(response.id())).orElseThrow();
		assertStoredAsPlaced(lines, shippingAddress, stored);

		// And the response represents the stored order, and points to it
		assertRepresents(stored, response);
		URI location = result.getResponseHeaders().getLocation();
		assertThat(location).isNotNull();
		assertThat(location.getPath()).isEqualTo(ORDERS + "/" + response.id());
	}

	@ParameterizedTest
	@MethodSource("invalidRequests")
	void rejectsAnInvalidValueNamingIt(PlaceOrderRequest request, String expectedCode, String expectedField,
			String expectedDetail) {
		// Given a request with a missing or invalid part
		// When it is placed
		ProblemDetail problem = placeRejected(request);

		// Then the domain rejects it, naming the value
		assertFieldProblem(HttpStatus.BAD_REQUEST, expectedCode, expectedField, expectedDetail, ORDERS, problem);
	}

	static Stream<Arguments> invalidRequests() {
		return Stream.of(
				// Lines
				invalid("no lines", PlaceOrderRequestMother.withoutLines(),
						"value.required", "lines", "lines must not be null"),
				invalid("empty lines", PlaceOrderRequestMother.withLines(),
						"value.empty", "lines", "lines must not be empty"),
				invalid("a missing line", PlaceOrderRequestMother.withLines(PlaceOrderLineRequestMother.random(), null),
						"value.required", "lines[1]", "lines[1] must not be null"),
				invalid("lines in different currencies",
						PlaceOrderRequestMother.withLines(PlaceOrderLineRequestMother.withUnitPriceCurrency(EUR),
								PlaceOrderLineRequestMother.withUnitPriceCurrency(USD)),
						"value.currency-mismatch", "total", "total must be in EUR, but was in USD"),
				// Product
				invalid("no product id", line(PlaceOrderLineRequestMother.withProductId(null)),
						"value.required", "productId", "productId must not be null"),
				invalid("no product name", line(PlaceOrderLineRequestMother.withProductName(null)),
						"value.required", "productName", "productName must not be null"),
				invalid("a blank product name", line(PlaceOrderLineRequestMother.withProductName("   ")),
						"value.blank", "productName", "productName must not be blank"),
				invalid("a product name of several lines", line(PlaceOrderLineRequestMother.withProductName("a\nb")),
						"value.multi-line", "productName", "productName must be a single line"),
				invalid("a too long product name", line(PlaceOrderLineRequestMother.withProductName("a".repeat(101))),
						"value.too-long", "productName", "productName must have at most 100 characters, but had 101"),
				// Unit price
				invalid("no unit price", line(PlaceOrderLineRequestMother.withoutUnitPrice()),
						"value.required", "price.amount", "price.amount must not be null"),
				invalid("no unit price currency",
						line(PlaceOrderLineRequestMother.withUnitPrice(new MoneyRequest(BigDecimal.TEN, null))),
						"value.required", "price.currency", "price.currency must not be null"),
				invalid("a negative unit price", line(PlaceOrderLineRequestMother.withUnitPriceAmount("-1")),
						"value.negative", "price", "price must not be negative: -1.00"),
				invalid("a unit price with too many decimals", line(PlaceOrderLineRequestMother.withUnitPriceAmount("12.505")),
						"value.too-many-decimals", "price", "price must have at most 2 decimals in EUR: 12.505"),
				// Quantity
				invalid("no quantity", line(PlaceOrderLineRequestMother.withQuantity(null)),
						"value.required", "quantity", "quantity must not be null"),
				invalid("zero units", line(PlaceOrderLineRequestMother.withQuantity(0)),
						"value.too-small", "quantity", "quantity must be at least 1, but was 0"),
				// Shipping address
				invalid("no shipping address", PlaceOrderRequestMother.withoutShippingAddress(),
						"value.required", "line1", "line1 must not be null"),
				invalid("a blank first address line", address(ShippingAddressRequestMother.withLine1("   ")),
						"value.blank", "addressLine", "addressLine must not be blank"),
				invalid("a too long second address line", address(ShippingAddressRequestMother.withLine2("a".repeat(256))),
						"value.too-long", "addressLine", "addressLine must have at most 255 characters, but had 256"),
				invalid("no city", address(ShippingAddressRequestMother.withCity(null)),
						"value.required", "city", "city must not be null"),
				invalid("a blank region", address(ShippingAddressRequestMother.withRegion("   ")),
						"value.blank", "region", "region must not be blank"),
				invalid("no postal code", address(ShippingAddressRequestMother.withPostalCode(null)),
						"value.required", "postalCode", "postalCode must not be null"),
				invalid("a postal code of another country", address(ShippingAddressRequestMother.withPostalCode("1234")),
						"value.invalid-postal-code", "postalCode", "postalCode is not valid for ES: 1234"),
				invalid("no country", address(ShippingAddressRequestMother.withCountry(null)),
						"value.required", "country", "country must not be null"),
				invalid("an unsupported country", address(ShippingAddressRequestMother.withCountry("DE")),
						"value.unsupported-country", "country", "country is not supported for shipping: DE"));
	}

	@ParameterizedTest
	@MethodSource("valuesOfTheWrongType")
	void rejectsAValueOfTheWrongTypeNamingItsPath(String request, String expectedField) {
		// Given a request with a value that does not match its type
		// When it is placed
		ProblemDetail problem = placeRejected(request);

		// Then it is rejected before reaching the domain, naming the JSON path of the value
		assertFieldProblem(HttpStatus.BAD_REQUEST, "request.invalid-format", expectedField,
				expectedField + " has an invalid format", ORDERS, problem);
	}

	static Stream<Arguments> valuesOfTheWrongType() {
		return Stream.of(
				wrongType("a malformed product id", "\"not-a-uuid\"", "\"12.50\"", "\"EUR\"", "2",
						"lines[0].productId"),
				wrongType("an amount that is not a number", "\"8f14e45f-ceea-4c6f-a8f2-5c9b8e4f1d2a\"", "\"twelve\"",
						"\"EUR\"", "2", "lines[0].unitPrice.amount"),
				wrongType("an unknown currency", "\"8f14e45f-ceea-4c6f-a8f2-5c9b8e4f1d2a\"", "\"12.50\"", "\"ZZZ\"",
						"2", "lines[0].unitPrice.currency"),
				wrongType("a quantity that is not a number", "\"8f14e45f-ceea-4c6f-a8f2-5c9b8e4f1d2a\"", "\"12.50\"",
						"\"EUR\"", "\"two\"", "lines[0].quantity"));
	}

	@Test
	void rejectsABodyThatIsNotJson() {
		// Given a body that is not valid JSON
		String request = "{\"lines\": [";

		// When it is placed
		ProblemDetail problem = placeRejected(request);

		// Then it is rejected as unreadable, without naming any field
		assertProblem(HttpStatus.BAD_REQUEST, "request.malformed-body", "The request body could not be read", ORDERS,
				problem);
	}

	/** Places the request, which may be a JSON text, expecting it to be rejected with a problem. */
	private ProblemDetail placeRejected(Object request) {
		return client.post()
				.uri(ORDERS)
				.contentType(MediaType.APPLICATION_JSON)
				.body(request)
				.exchange()
				.expectStatus().isBadRequest()
				.expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.expectBody(ProblemDetail.class)
				.returnResult()
				.getResponseBody();
	}

	private static Arguments invalid(String scenario, PlaceOrderRequest request, String code, String field,
			String detail) {
		return arguments(named(scenario, request), code, field, detail);
	}

	private static PlaceOrderRequest line(PlaceOrderLineRequest line) {
		return PlaceOrderRequestMother.withLine(line);
	}

	private static PlaceOrderRequest address(ShippingAddressRequest address) {
		return PlaceOrderRequestMother.withShippingAddress(address);
	}

	/** A request with a single line, whose values are given as JSON tokens. */
	private static Arguments wrongType(String scenario, String productId, String amount, String currency,
			String quantity, String field) {
		String request = """
				{
				  "lines": [{
				    "productId": %s,
				    "productName": "Keyboard",
				    "unitPrice": {"amount": %s, "currency": %s},
				    "quantity": %s
				  }]
				}
				""".formatted(productId, amount, currency, quantity);
		return arguments(named(scenario, request), field);
	}

}
