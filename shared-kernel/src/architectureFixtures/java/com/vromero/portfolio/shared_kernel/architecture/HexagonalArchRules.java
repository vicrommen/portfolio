package com.vromero.portfolio.shared_kernel.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Hexagonal architecture rules (ADR-0014), shared by every Java project of the platform. Apply them
 * with {@code ArchTests.in(HexagonalArchRules.class)} on the production code
 * ({@link ImportOptions.ProductionCode}).
 */
public final class HexagonalArchRules {

	private static final String DOMAIN = "Domain";
	private static final String APPLICATION = "Application";
	private static final String INFRASTRUCTURE = "Infrastructure";

	@ArchTest
	public static final ArchRule layerDependenciesPointInwards = layeredArchitecture()
			.consideringOnlyDependenciesInLayers()
			.withOptionalLayers(true)
			.layer(DOMAIN).definedBy("..domain..")
			.layer(APPLICATION).definedBy("..application..")
			.layer(INFRASTRUCTURE).definedBy("..infrastructure..")
			.whereLayer(INFRASTRUCTURE).mayNotBeAccessedByAnyLayer()
			.whereLayer(APPLICATION).mayOnlyBeAccessedByLayers(INFRASTRUCTURE)
			.whereLayer(DOMAIN).mayOnlyBeAccessedByLayers(APPLICATION, INFRASTRUCTURE)
			.because("dependencies must point inwards: infrastructure -> application -> domain (ADR-0014)");

	@ArchTest
	public static final ArchRule domainIsFrameworkFree = classes()
			.that().resideInAPackage("..domain..")
			.should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..")
			// Never empty: every project has at least a domain package-info (ADR-0015). An empty
			// result means the production code was not imported, which must fail instead of passing.
			.allowEmptyShould(false)
			.because("the domain layer must not depend on any framework (ADR-0014)");

	private HexagonalArchRules() {
	}

}
