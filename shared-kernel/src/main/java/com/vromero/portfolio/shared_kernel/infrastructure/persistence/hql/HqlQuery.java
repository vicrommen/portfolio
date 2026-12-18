package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import java.util.Map;

/**
 * A search translated to HQL by {@link HqlCriteriaTranslator}: the query of the page, the query of the total
 * number of items, the parameters both of them bind, and the range of the page, to apply with
 * {@code setFirstResult} and {@code setMaxResults}.
 */
public record HqlQuery(String select, String count, Map<String, Object> parameters, int firstResult,
		int maxResults) {

	public HqlQuery {
		parameters = Map.copyOf(parameters);
	}

}
