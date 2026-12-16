package com.vromero.portfolio.order_service.order;

import static com.vromero.portfolio.order_service.order.domain.status.OrderStatus.CANCELLATION_REQUESTED;
import static com.vromero.portfolio.order_service.order.domain.status.OrderStatus.CANCELLED;
import static com.vromero.portfolio.order_service.order.domain.status.OrderStatus.CONFIRMED;
import static com.vromero.portfolio.order_service.order.domain.status.OrderStatus.PENDING;
import static com.vromero.portfolio.order_service.order.domain.status.OrderStatus.REJECTED;
import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.OrderResponseAssertions.assertAnswersPage;
import static com.vromero.portfolio.shared_kernel.utils.mothers.criteria.PageMother.firstWithAll;
import static com.vromero.portfolio.shared_kernel.utils.mothers.criteria.PageMother.withItems;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.net.URI;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.order_service.AbstractEndToEndTest;
import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.utils.mothers.order.CreatedAtMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CustomerIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Searches orders through the API. The orders are stored with the repository (ADR-0051), since the API
 * cannot place them for a given customer, in a given status or at a given moment, and the database is
 * emptied before each test, so that a search finds only the orders of its test (ADR-0052).
 * <p>
 * Most searches run against the same orders, {@link #A} to {@link #F}, designed so that every case
 * leaves some of them out. Their ids are numbered after their letter, so a search without sorts answers
 * them in that order.
 */
class SearchOrdersEndToEndTest extends AbstractEndToEndTest {

	private static final String ORDERS = "/api/v1/orders";

	private static final int DEFAULT_SIZE = 20;

	private static final CustomerId ALICE = CustomerIdMother.random();

	private static final CustomerId BOB = CustomerIdMother.random();

	private static final CustomerId CAROL = CustomerIdMother.random();

	private static final Instant ONE_HOUR_AGO = InstantMother.hoursBeforePast(1);

	private static final Instant TWO_HOURS_AGO = InstantMother.hoursBeforePast(2);

	private static final Instant THREE_HOURS_AGO = InstantMother.hoursBeforePast(3);

	// The orders A to F: id, customer, status and creation moment.
	private static final Order A = OrderMother.withSearchFields(OrderIdMother.numbered(1), ALICE, PENDING,
			CreatedAtMother.at(THREE_HOURS_AGO));

	private static final Order B = OrderMother.withSearchFields(OrderIdMother.numbered(2), ALICE, CONFIRMED,
			CreatedAtMother.at(TWO_HOURS_AGO));

	private static final Order C = OrderMother.withSearchFields(OrderIdMother.numbered(3), BOB, CONFIRMED,
			CreatedAtMother.at(ONE_HOUR_AGO));

	private static final Order D = OrderMother.withSearchFields(OrderIdMother.numbered(4), BOB, CANCELLED,
			CreatedAtMother.at(TWO_HOURS_AGO));

	private static final Order E = OrderMother.withSearchFields(OrderIdMother.numbered(5), CAROL, REJECTED,
			CreatedAtMother.at(ONE_HOUR_AGO));

	private static final Order F = OrderMother.withSearchFields(OrderIdMother.numbered(6), CAROL,
			CANCELLATION_REQUESTED, CreatedAtMother.at(THREE_HOURS_AGO));

	private static final List<Order> ORDERS_A_TO_F = List.of(A, B, C, D, E, F);

	/** The order in which the database sorts ids: by their bytes, which is the order of their text. */
	private static final Comparator<Order> BY_ID = Comparator.comparing(order -> order.id().value().toString());

	@Autowired
	private OrderRepository orderRepository;

	@BeforeEach
	void startWithAnEmptyDatabase() {
		emptyTheDatabase();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void answersThePageOfTheOrdersThatMeetTheCriteria(String query, Page<Order> expected) {
		// Given the orders A to F
		ORDERS_A_TO_F.forEach(this::store);

		// When they are searched with the query string
		ResponseSpec response = search(query);

		// Then the expected page is answered
		assertAnswersPage(expected, response);
	}

	static Stream<Arguments> answersThePageOfTheOrdersThatMeetTheCriteria() {
		return Stream.of(
				searching("no criteria: the first page of the default size, by id", "",
						firstWithAll(DEFAULT_SIZE, A, B, C, D, E, F)),

				searching("customer equal to one", "customerId[eq]=" + ALICE.value(),
						firstWithAll(DEFAULT_SIZE, A, B)),
				searching("customer in a list, repeating the parameter",
						"customerId[in]=" + BOB.value() + "&customerId[in]=" + CAROL.value(),
						firstWithAll(DEFAULT_SIZE, C, D, E, F)),

				searching("status equal to one", "status[eq]=CONFIRMED",
						firstWithAll(DEFAULT_SIZE, B, C)),
				searching("status not equal to one", "status[ne]=PENDING",
						firstWithAll(DEFAULT_SIZE, B, C, D, E, F)),
				searching("status in a list, repeating the parameter", "status[in]=CONFIRMED&status[in]=CANCELLED",
						firstWithAll(DEFAULT_SIZE, B, C, D)),
				searching("status not in a list, repeating the parameter",
						"status[nin]=CONFIRMED&status[nin]=CANCELLED",
						firstWithAll(DEFAULT_SIZE, A, E, F)),

				searching("created after a moment", "createdAt[gt]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, C, E)),
				searching("created at or after a moment", "createdAt[gte]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, B, C, D, E)),
				searching("created before a moment", "createdAt[lt]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, A, F)),
				searching("created at or before a moment", "createdAt[lte]=" + TWO_HOURS_AGO,
						firstWithAll(DEFAULT_SIZE, A, B, D, F)),
				searching("created between two moments, separated by a comma",
						"createdAt[between]=" + TWO_HOURS_AGO + "," + ONE_HOUR_AGO,
						firstWithAll(DEFAULT_SIZE, B, C, D, E)),

				searching("several filters, all of them met",
						"customerId[eq]=" + ALICE.value() + "&status[eq]=CONFIRMED",
						firstWithAll(DEFAULT_SIZE, B)),
				searching("several filters on the same field, all of them met",
						"createdAt[gt]=" + THREE_HOURS_AGO + "&createdAt[lt]=" + ONE_HOUR_AGO,
						firstWithAll(DEFAULT_SIZE, B, D)),
				searching("no order meets the filters", "customerId[eq]=" + ALICE.value() + "&status[eq]=CANCELLED",
						firstWithAll(DEFAULT_SIZE)),

				searching("sorted ascending by default, ties by id", "sort=createdAt",
						firstWithAll(DEFAULT_SIZE, A, F, B, D, C, E)),
				searching("sorted ascending, ties by id", "sort=createdAt,asc",
						firstWithAll(DEFAULT_SIZE, A, F, B, D, C, E)),
				searching("sorted descending, ties by id", "sort=createdAt,desc",
						firstWithAll(DEFAULT_SIZE, C, E, B, D, A, F)),

				searching("a page of a size", "page=1&size=2",
						withItems(1, 2, 6, C, D)),
				searching("the last page, partial", "page=1&size=4",
						withItems(1, 4, 6, E, F)),
				searching("a page after the last one", "page=2&size=4",
						withItems(2, 4, 6)),

				searching("filtered and sorted",
						"customerId[in]=" + ALICE.value() + "&customerId[in]=" + CAROL.value() + "&sort=createdAt,desc",
						firstWithAll(DEFAULT_SIZE, E, B, A, F)),
				searching("filtered, sorted and paged", "status[ne]=PENDING&sort=createdAt,desc&page=1&size=2",
						withItems(1, 2, 5, B, D)));
	}

	@Test
	void answersAnEmptyPageWhenThereAreNoOrders() {
		// When the orders are searched
		ResponseSpec response = search("");

		// Then the first page is answered, empty and without pages
		assertAnswersPage(firstWithAll(DEFAULT_SIZE), response);
	}

	@Test
	void answersTwentyOrdersByDefault() {
		// Given more orders than fit in a page of the default size
		List<Order> stored = IntStream.range(0, DEFAULT_SIZE + 1)
				.mapToObj(index -> store(OrderMother.random()))
				.sorted(BY_ID)
				.toList();

		// When the orders are searched without paging
		ResponseSpec response = search("");

		// Then the first twenty orders by id are answered, with the total of orders
		Order[] firstTwenty = stored.subList(0, DEFAULT_SIZE).toArray(Order[]::new);
		assertAnswersPage(withItems(0, DEFAULT_SIZE, stored.size(), firstTwenty), response);
	}

	@Test
	void acceptsTheBracketsOfAFilterWithoutEncoding() {
		// Given the orders A to F
		ORDERS_A_TO_F.forEach(this::store);

		// When they are filtered with the brackets of the operator sent as they are, as curl -g does
		ResponseSpec response = client.get().uri(URI.create(ORDERS + "?status[eq]=CONFIRMED")).exchange();

		// Then the filter is applied
		assertAnswersPage(firstWithAll(DEFAULT_SIZE, B, C), response);
	}

	/** Searches the orders with the given query string, with its brackets encoded as a client would. */
	private ResponseSpec search(String query) {
		return client.get().uri(query.isEmpty() ? ORDERS : ORDERS + "?" + query).exchange();
	}

	/** Stores the order as a new one. */
	private Order store(Order order) {
		return orderRepository.save(OrderMother.withVersion(order, null));
	}

	private static Arguments searching(String scenario, String query, Page<Order> expected) {
		return arguments(named(scenario, query), expected);
	}

}
