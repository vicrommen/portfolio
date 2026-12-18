package com.vromero.portfolio.shared_kernel.utils.mothers.hql;

import java.util.Map;

import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;

/**
 * Creates mappings from the names of fields to the attributes of an entity for tests, as
 * {@code HqlCriteriaTranslator} receives them. Their fields match those of {@code SearchableFieldsMother}.
 */
public final class FieldNameMappingMother {

	private FieldNameMappingMother() {
	}

	/** The creation instant, stored in the attribute {@code creationMoment}. */
	public static Map<String, String> createdAtAsCreationMoment() {
		return Map.of(SortMother.field(), "creationMoment");
	}

}
