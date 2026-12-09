package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.BETWEEN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.EQ;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.GTE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.IN;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LT;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.LTE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.NE;
import static com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator.NIN;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.timestamp.CreatedAt;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.Field;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.Fields;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.ValueParser;

/**
 * White list of the fields an order search may use (ADR-0039), with the HQL paths of the alias
 * {@code o} of {@link OrderEntity}. Any other field is rejected before querying. The fields and
 * operators are documented in {@code OrderQueryRepository.search}.
 */
final class OrderPostgreSqlFieldsWhiteList {

	/**
	 * The bounds of a creation range are not creation moments, and may be in the future, so they are
	 * validated as restored moments.
	 */
	private static final Fields INSTANCE = Fields.of(
			Field.filterable("customerId", "o.customerId", ValueParser.uuid(CustomerId::of), EQ, IN),
			Field.filterable("status", "o.status", ValueParser.enumeration(OrderStatus.class), EQ, NE, IN, NIN),
			Field.filterable("createdAt", "o.createdAt", ValueParser.instant(CreatedAt::restore), GT, GTE, LT, LTE,
					BETWEEN).andSortable());

	private OrderPostgreSqlFieldsWhiteList() {
	}

	static Fields instance() {
		return INSTANCE;
	}

}
