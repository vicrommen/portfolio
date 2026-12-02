package com.vromero.portfolio.order_service;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Enforces the hexagonal architecture rules of ADR-0014 on the production code.
 */
@AnalyzeClasses(packages = "com.vromero.portfolio.order_service", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

	private static final String DOMAIN = "Domain";
	private static final String APPLICATION = "Application";
	private static final String INFRASTRUCTURE = "Infrastructure";

	@ArchTest
	static final ArchRule layerDependenciesPointInwards = layeredArchitecture()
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
	static final ArchRule domainIsFrameworkFree = classes()
			.that().resideInAPackage("..domain..")
			.should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..")
			.allowEmptyShould(true)
			.because("the domain layer must not depend on any framework (ADR-0014)");

}
