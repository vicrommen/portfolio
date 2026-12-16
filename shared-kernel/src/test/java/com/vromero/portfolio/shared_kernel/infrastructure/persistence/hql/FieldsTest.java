package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.InvalidFilterExceptionAssertions.assertRejectedInFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.FieldsAssertions.assertRejectedAsUnknownFilterField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.FieldsAssertions.assertRejectedAsUnsupportedOperator;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.FieldsAssertions.assertRejectedAsUnsupportedSortField;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.hql.FieldsMother;

class FieldsTest {

	private final Fields whiteList = FieldsMother.whiteList();

	@Test
	void returnsTheFieldOfAFilterInTheWhiteList() {
		// Given a filter on a field of the white list, with an operator it supports
		Filter filter = FilterMother.equalTo();

		// When the white list is asked for its field
		Field field = whiteList.requireFilterable(filter);

		// Then it returns the field of the white list
		assertThat(field.path()).isEqualTo("o.status");
	}

	@Test
	void rejectsAFilterOnAnUnknownField() {
		// Given a filter on a field that is not in the white list
		Filter filter = Filter.of("password", FilterOperator.EQ, "secret");

		// When the white list is asked for its field
		// Then it is rejected as unknown
		assertRejectedInFilter("password", FilterOperator.EQ,
				cause -> assertRejectedAsUnknownFilterField("password", cause), () -> whiteList.requireFilterable(filter));
	}

	@Test
	void rejectsAFilterWithAnOperatorItsFieldDoesNotSupport() {
		// Given a filter on a field of the white list, with an operator it does not support
		Filter filter = Filter.of(FilterMother.field(), FilterOperator.CONTAINS, FilterMother.value());

		// When the white list is asked for its field
		// Then it is rejected as unsupported, with the operators the field supports
		assertRejectedInFilter(FilterMother.field(), FilterOperator.CONTAINS,
				cause -> assertRejectedAsUnsupportedOperator("[EQ, NE, IN, NIN]", FilterOperator.CONTAINS, cause),
				() -> whiteList.requireFilterable(filter));
	}

	@Test
	void returnsTheFieldOfASortOnASortableField() {
		// Given a sort on a sortable field of the white list
		Sort sort = SortMother.newestFirst();

		// When the white list is asked for its field
		Field field = whiteList.requireSortable(sort);

		// Then it returns the field of the white list
		assertThat(field.path()).isEqualTo("o.createdAt");
	}

	@Test
	void rejectsASortOnAnUnknownField() {
		// Given a sort on a field that is not in the white list
		Sort sort = Sort.of("password", SortDirection.ASC);

		// When the white list is asked for its field
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField("password", () -> whiteList.requireSortable(sort));
	}

	@Test
	void rejectsASortOnAFieldThatIsNotSortable() {
		// Given a sort on a field of the white list that cannot be sorted by
		Sort sort = Sort.of(FilterMother.field(), SortDirection.ASC);

		// When the white list is asked for its field
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField(FilterMother.field(), () -> whiteList.requireSortable(sort));
	}

	@Test
	void rejectsTwoFieldsWithTheSameName() {
		// Given two fields with the same name
		Field field = FieldsMother.status();

		// When a white list is created with both
		// Then it is rejected
		assertThatIllegalStateException().isThrownBy(() -> Fields.of(field, field));
	}

}
