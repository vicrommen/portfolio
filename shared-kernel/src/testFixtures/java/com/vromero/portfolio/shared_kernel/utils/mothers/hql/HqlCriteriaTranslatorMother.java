package com.vromero.portfolio.shared_kernel.utils.mothers.hql;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql.HqlCriteriaTranslator;

/**
 * Creates translators of searches to HQL for tests, as the subclass of a read repository declares
 * them, over the entity {@code OrderEntity} with the alias {@code o}.
 */
public final class HqlCriteriaTranslatorMother {

	private HqlCriteriaTranslatorMother() {
	}

	/** A translator whose entity has an attribute with the name of each field. */
	public static HqlCriteriaTranslator withoutMapping() {
		return new HqlCriteriaTranslator("OrderEntity", "o") {
		};
	}

	/** A translator whose entity stores the creation instant in {@code creationMoment}. */
	public static HqlCriteriaTranslator withCreatedAtAsCreationMoment() {
		return new HqlCriteriaTranslator("OrderEntity", "o", FieldNameMappingMother.createdAtAsCreationMoment()) {
		};
	}

}
