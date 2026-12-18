package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.order_service.AbstractIntegrationTest;
import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CreatedAtMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CustomerIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.order_service.utils.mothers.order.search.OrderFilterMother;
import com.vromero.portfolio.order_service.utils.mothers.order.search.OrderSortMother;
import com.vromero.portfolio.order_service.utils.mothers.order.search.OrderValidatedCriteriaMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * The database is shared by every test, so each search is restricted to the orders of a new
 * customer.
 */
class PostgreSqlOrderQueryRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Autowired
	private OrderRepository orderRepository;

	private final CustomerId customerId = CustomerIdMother.random();

	@Test
	void findsAStoredOrder() {
		// Given a stored order whose address has every optional part
		Order order = OrderMother.withShippingAddress(OrderMother.random(), AddressMother.inSpain());
		Order saved = orderRepository.save(OrderMother.withVersion(order, null));

		// When it is searched by its id
		Optional<Order> found = orderQueryRepository.findById(saved.id());

		// Then it is found as it was stored, with its version
		assertThat(found).isPresent();
		assertSameState(saved, found.get());
	}

	@Test
	void findsNothingForAnOrderThatIsNotStored() {
		// Given an order id that is not stored
		// When it is searched
		Optional<Order> found = orderQueryRepository.findById(OrderIdMother.random());

		// Then nothing is found
		assertThat(found).isEmpty();
	}

	@Test
	void searchesTheOrdersOfACustomerAsTheyWereStored() {
		// Given two stored orders of a customer and one of another customer
		Order first = store(OrderMother.random());
		Order second = store(OrderMother.random());
		orderRepository.save(OrderMother.withVersion(OrderMother.random(), null));

		// When the orders of the customer are searched
		Page<Order> page = orderQueryRepository.search(OrderValidatedCriteriaMother.ofCustomer(customerId, List.of(), List.of()));

		// Then only the orders of the customer are found, as they were stored
		assertThat(page.totalItems()).isEqualTo(2);
		assertThat(page.items()).extracting(Order::id).containsExactlyInAnyOrder(first.id(), second.id());
		Order found = page.items().stream().filter(order -> order.id().equals(first.id())).findFirst().orElseThrow();
		assertSameState(first, found);
	}

	@ParameterizedTest
	@CsvSource({
			"EQ, CONFIRMED, CONFIRMED",
			"NE, CONFIRMED, PENDING;CANCELLED",
			"IN, PENDING;CONFIRMED, PENDING;CONFIRMED",
			"NIN, PENDING;CONFIRMED, CANCELLED" })
	void filtersByStatus(FilterOperator operator, String values, String expected) {
		// Given stored orders of a customer in several statuses
		store(OrderMother.withStatus(OrderMother.random(), OrderStatus.PENDING));
		store(OrderMother.withStatus(OrderMother.random(), OrderStatus.CONFIRMED));
		store(OrderMother.withStatus(OrderMother.random(), OrderStatus.CANCELLED));

		// When they are filtered by status
		Filter filter = OrderFilterMother.byStatuses(operator, statuses(values));
		Page<Order> page = orderQueryRepository.search(
				OrderValidatedCriteriaMother.ofCustomer(customerId, List.of(filter), List.of()));

		// Then only the orders in the expected statuses are found
		assertThat(page.items()).extracting(Order::status)
				.containsExactlyInAnyOrderElementsOf(statuses(expected));
	}

	@ParameterizedTest
	@CsvSource({
			"GT, 2, , 1",
			"GTE, 2, , 2;1",
			"LT, 2, , 3",
			"LTE, 2, , 3;2",
			"BETWEEN, 3, 2, 3;2" })
	void filtersByCreationMoment(FilterOperator operator, int hoursAgo, Integer otherHoursAgo, String expectedHoursAgo) {
		// Given stored orders of a customer created one, two and three hours ago
		storeCreatedHoursAgo(1);
		storeCreatedHoursAgo(2);
		storeCreatedHoursAgo(3);

		// When they are filtered by their creation moment
		List<Instant> moments = new ArrayList<>(List.of(InstantMother.hoursBeforePast(hoursAgo)));
		if (otherHoursAgo != null) {
			moments.add(InstantMother.hoursBeforePast(otherHoursAgo));
		}
		Filter filter = OrderFilterMother.byCreationMoments(operator, moments);
		Page<Order> page = orderQueryRepository.search(
				OrderValidatedCriteriaMother.ofCustomer(customerId, List.of(filter), List.of()));

		// Then only the orders created in the range are found
		assertThat(page.items()).extracting(order -> order.createdAt().value())
				.containsExactlyInAnyOrderElementsOf(
						Arrays.stream(expectedHoursAgo.split(";")).map(hours -> InstantMother.hoursBeforePast(Integer.parseInt(hours))).toList());
	}

	@Test
	void sortsNewestFirstAndReturnsThePageWithTheTotal() {
		// Given stored orders of a customer created one, two and three hours ago
		Order newest = storeCreatedHoursAgo(1);
		Order middle = storeCreatedHoursAgo(2);
		Order oldest = storeCreatedHoursAgo(3);
		List<Sort> newestFirst = List.of(OrderSortMother.newestFirst());

		// When they are searched newest first, two per page
		Page<Order> first = orderQueryRepository.search(
				OrderValidatedCriteriaMother.ofCustomer(customerId, List.of(), newestFirst, 0, 2));
		Page<Order> second = orderQueryRepository.search(
				OrderValidatedCriteriaMother.ofCustomer(customerId, List.of(), newestFirst, 1, 2));

		// Then each page has its orders in order, and both have the total
		assertThat(first.items()).extracting(Order::id).containsExactly(newest.id(), middle.id());
		assertThat(second.items()).extracting(Order::id).containsExactly(oldest.id());
		assertThat(first.totalItems()).isEqualTo(3);
		assertThat(second.totalItems()).isEqualTo(3);
	}

	@Test
	void neitherRepeatsNorSkipsOrdersWithTheSameSortValue() {
		// Given stored orders of a customer created at the same moment
		Order first = storeCreatedHoursAgo(1);
		Order second = storeCreatedHoursAgo(1);
		Order third = storeCreatedHoursAgo(1);
		List<Sort> newestFirst = List.of(OrderSortMother.newestFirst());

		// When they are searched one per page
		List<OrderId> found = new ArrayList<>();
		for (int page = 0; page < 3; page++) {
			found.addAll(orderQueryRepository.search(
					OrderValidatedCriteriaMother.ofCustomer(customerId, List.of(), newestFirst, page, 1)).items().stream()
					.map(Order::id).toList());
		}

		// Then every order is found once, since the id breaks the tie
		assertThat(found).containsExactlyInAnyOrder(first.id(), second.id(), third.id());
	}

	/** Stores the order as a new order of the customer of the test. */
	private Order store(Order order) {
		return orderRepository.save(OrderMother.withVersion(OrderMother.withCustomerId(order, customerId), null));
	}

	private Order storeCreatedHoursAgo(int hours) {
		return store(OrderMother.withCreatedAt(OrderMother.random(), CreatedAtMother.at(InstantMother.hoursBeforePast(hours))));
	}

	/** The statuses of a parameter of the test, separated by semicolons. */
	private static List<OrderStatus> statuses(String names) {
		return Arrays.stream(names.split(";")).map(OrderStatus::valueOf).toList();
	}

}
