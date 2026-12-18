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
import com.vromero.portfolio.order_service.utils.mothers.order.search.OrderFilterMother;
import com.vromero.portfolio.order_service.utils.mothers.order.search.OrderSortMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;

class SearchOrdersWhiteListTest {

	@Test
	void acceptsACustomerIdAsItsUuid() {
		// Given a search by customer id
		UUID customerId = CustomerIdMother.validValue();
		Filter filter = OrderFilterMother.byCustomerId(FilterOperator.EQ, customerId);
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the orders
		ValidatedCriteria validated = criteria.validate(SearchOrdersWhiteList.instance());

		// Then its value is the UUID of the customer id
		assertValidatedFrom(filter, List.of(customerId), false, validated.filters().getFirst());
	}

	@Test
	void rejectsACustomerIdTheCustomerIdDoesNotAccept() {
		// Given a search by customer id, with a UUID that is not version 4
		UUID customerId = CustomerIdMother.nonVersion4Value();
		Filter filter = OrderFilterMother.byCustomerId(FilterOperator.EQ, customerId);
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the orders
		// Then it is rejected in that filter, as the customer id rejects it
		assertRejectedInFilter(filter.field(), filter.operator(),
				cause -> assertRejectedAsNotVersion4(customerId, cause),
				() -> criteria.validate(SearchOrdersWhiteList.instance()));
	}

	@Test
	void rejectsAnOperatorTheCustomerIdDoesNotSupport() {
		// Given a search by customer id, with an operator it does not support
		Filter filter = OrderFilterMother.byCustomerId(FilterOperator.GT, CustomerIdMother.validValue());
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the orders
		// Then it is rejected in that filter, with the operators the customer id supports
		assertRejectedInFilter(filter.field(), filter.operator(),
				cause -> assertRejectedAsUnsupportedOperator("[EQ, IN]", filter.operator(), cause),
				() -> criteria.validate(SearchOrdersWhiteList.instance()));
	}

	@Test
	void acceptsAStatusAsItsConstant() {
		// Given a search by two statuses
		List<OrderStatus> statuses = List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED);
		Filter filter = OrderFilterMother.byStatuses(FilterOperator.IN, statuses);
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the orders
		ValidatedCriteria validated = criteria.validate(SearchOrdersWhiteList.instance());

		// Then its values are the constants of the statuses
		assertValidatedFrom(filter, statuses, false, validated.filters().getFirst());
	}

	@Test
	void acceptsACreationRangeAsInstants() {
		// Given a search by creation moment, between two moments, the second one in the future
		List<Instant> moments = List.of(InstantMother.past(), InstantMother.future());
		Filter filter = OrderFilterMother.byCreationMoments(FilterOperator.BETWEEN, moments);
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the orders
		ValidatedCriteria validated = criteria.validate(SearchOrdersWhiteList.instance());

		// Then its values are both instants
		assertValidatedFrom(filter, moments, false, validated.filters().getFirst());
	}

	@Test
	void acceptsSortingByTheCreationMoment() {
		// Given a search sorted by creation moment
		Criteria criteria = CriteriaMother.withSorts(OrderSortMother.newestFirst());

		// When it is validated against the white list of the orders
		ValidatedCriteria validated = criteria.validate(SearchOrdersWhiteList.instance());

		// Then it keeps the sort
		assertThat(validated.sorts()).isEqualTo(criteria.sorts());
	}

	@Test
	void rejectsSortingByTheStatus() {
		// Given a search sorted by status, which cannot be sorted by
		Sort sort = OrderSortMother.byStatus();
		Criteria criteria = CriteriaMother.withSorts(sort);

		// When it is validated against the white list of the orders
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField(sort.field(), () -> criteria.validate(SearchOrdersWhiteList.instance()));
	}

	@Test
	void rejectsAPartOfTheOrderThatIsNotSearchable() {
		// Given a search by a part of the order that is not in the white list
		Filter filter = OrderFilterMother.byNonSearchableField();
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the orders
		// Then it is rejected in that filter, as unknown
		assertRejectedInFilter(filter.field(), filter.operator(),
				cause -> assertRejectedAsUnknownFilterField(filter.field(), cause),
				() -> criteria.validate(SearchOrdersWhiteList.instance()));
	}

}
