package com.vromero.portfolio.shared_kernel.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Persistence rules (ADR-0041), shared by every Java project of the platform. Apply them with
 * {@code ArchTests.in(PersistenceArchRules.class)} on the production code
 * ({@link ImportOptions.ProductionCode}).
 */
public final class PersistenceArchRules {

	/**
	 * Base interface of every Spring Data repository. It is named instead of referenced, so that the
	 * shared kernel does not depend on Spring.
	 */
	private static final String SPRING_DATA_REPOSITORY = ClassNames
			.existing("org.springframework.data.repository.Repository");

	@ArchTest
	public static final ArchRule springDataRepositoriesAreOnlyVisibleInTheirAdapterPackage = classes()
			.that().areInterfaces()
			.and().areAssignableTo(SPRING_DATA_REPOSITORY)
			.should().notBePublic()
			.andShould().resideInAPackage("..infrastructure.persistence..")
			.allowEmptyShould(true)
			.because("only the adapters of its package use a Spring Data repository, so the ports, the mapper "
					+ "and the version handling cannot be bypassed (ADR-0041)");

	private PersistenceArchRules() {
	}

}
