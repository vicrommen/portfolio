package com.vromero.portfolio.order_service.order.application.search;

import static com.vromero.portfolio.order_service.utils.assertions.order.CustomerIdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.InvalidFilterExceptionAssertions.assertRejectedInFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnknownFilterField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedOperator;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedSortField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedFilterAssertions.assertValidatedFrom;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.utils.mothers.order.CustomerIdMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;

class SearchOrdersWhiteListTest {

	@Test
	void acceptsACustomerIdAsItsUuid() {
		// Given a filter on the customer id
		UUID customerId = CustomerIdMother.validValue();
		Filter filter = Filter.of("customerId", FilterOperator.EQ, customerId.toString());

		// When it is validated against the white list of the orders
		ValidatedCriteria validated = validate(filter);

		// Then its value is the UUID of the customer id
		assertValidatedFrom(filter, List.of(customerId), false, validated.filters().getFirst());
	}

	@Test
	void rejectsACustomerIdTheCustomerIdDoesNotAccept() {
		// Given a filter on the customer id, with a UUID that is not version 4
		UUID customerId = CustomerIdMother.nonVersion4Value();
		Filter filter = Filter.of("customerId", FilterOperator.EQ, customerId.toString());

		// When it is validated against the white list of the orders
		// Then it is rejected in that filter, as the customer id rejects it
		assertRejectedInFilter("customerId", FilterOperator.EQ,
				cause -> assertRejectedAsNotVersion4(customerId, cause), () -> validate(filter));
	}

	@Test
	void rejectsAnOperatorTheCustomerIdDoesNotSupport() {
		// Given a filter on the customer id, with an operator it does not support
		Filter filter = Filter.of("customerId", FilterOperator.GT, CustomerIdMother.validValue().toString());

		// When it is validated against the white list of the orders
		// Then it is rejected in that filter, with the operators the customer id supports
		assertRejectedInFilter("customerId", FilterOperator.GT,
				cause -> assertRejectedAsUnsupportedOperator("[EQ, IN]", FilterOperator.GT, cause),
				() -> validate(filter));
	}

	@Test
	void acceptsAStatusAsItsConstant() {
		// Given a filter on the status, with two statuses
		Filter filter = Filter.of("status", FilterOperator.IN, List.of("PENDING", "CONFIRMED"));

		// When it is validated against the white list of the orders
		ValidatedCriteria validated = validate(filter);

		// Then its values are the constants of the statuses
		assertValidatedFrom(filter, List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED), false,
				validated.filters().getFirst());
	}

	@Test
	void acceptsACreationRangeAsInstants() {
		// Given a filter on the creation instant, between two moments, the second one in the future
		Instant from = InstantMother.past();
		Instant to = InstantMother.future();
		Filter filter = Filter.of("createdAt", FilterOperator.BETWEEN, List.of(from.toString(), to.toString()));

		// When it is validated against the white list of the orders
		ValidatedCriteria validated = validate(filter);

		// Then its values are both instants
		assertValidatedFrom(filter, List.of(from, to), false, validated.filters().getFirst());
	}

	@Test
	void acceptsSortingByTheCreationInstant() {
		// Given a search sorted by the creation instant
		Criteria criteria = Criteria.of(List.of(), List.of(Sort.of("createdAt", SortDirection.DESC)), 0,
				CriteriaMother.size());

		// When it is validated against the white list of the orders
		ValidatedCriteria validated = criteria.validate(SearchOrdersWhiteList.instance());

		// Then it keeps the sort
		assertThat(validated.sorts()).isEqualTo(criteria.sorts());
	}

	@Test
	void rejectsSortingByTheStatus() {
		// Given a search sorted by the status, which cannot be sorted by
		Criteria criteria = Criteria.of(List.of(), List.of(Sort.of("status", SortDirection.ASC)), 0,
				CriteriaMother.size());

		// When it is validated against the white list of the orders
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField("status", () -> criteria.validate(SearchOrdersWhiteList.instance()));
	}

	@Test
	void rejectsAFieldOfTheOrderThatIsNotSearchable() {
		// Given a filter on a field of the order that is not in the white list
		Filter filter = Filter.of("shippingAddress", FilterOperator.EQ, "Main Street");

		// When it is validated against the white list of the orders
		// Then it is rejected in that filter, as unknown
		assertRejectedInFilter("shippingAddress", FilterOperator.EQ,
				cause -> assertRejectedAsUnknownFilterField("shippingAddress", cause), () -> validate(filter));
	}

	private static ValidatedCriteria validate(Filter filter) {
		return Criteria.of(List.of(filter), List.of(), 0, CriteriaMother.size())
				.validate(SearchOrdersWhiteList.instance());
	}

}
