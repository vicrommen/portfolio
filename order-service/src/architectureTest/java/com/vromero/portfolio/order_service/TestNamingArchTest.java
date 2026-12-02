package com.vromero.portfolio.order_service;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.vromero.portfolio.order_service.TestSuites.ARCHITECTURE;
import static com.vromero.portfolio.order_service.TestSuites.INTEGRATION;
import static com.vromero.portfolio.order_service.TestSuites.TEST_CLASSES;
import static com.vromero.portfolio.order_service.TestSuites.UNIT;
import static com.vromero.portfolio.order_service.TestSuites.inSuite;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Enforces the test class suffix of each test suite (ADR-0024), so a test is always in the suite
 * that matches its kind.
 */
@AnalyzeClasses(packages = "com.vromero.portfolio.order_service", importOptions = TestSuites.TestCode.class)
class TestNamingArchTest {

	private static final String BECAUSE = "each kind of test has its own suffix and suite (ADR-0022, ADR-0024)";

	@ArchTest
	static final ArchRule unitTestsEndWithTest = classes()
			.that(TEST_CLASSES).and(inSuite(UNIT))
			.should().haveSimpleNameEndingWith("Test")
			.andShould().haveSimpleNameNotEndingWith("IntegrationTest")
			.andShould().haveSimpleNameNotEndingWith("ArchTest")
			.allowEmptyShould(true)
			.because(BECAUSE);

	@ArchTest
	static final ArchRule integrationTestsEndWithIntegrationTest = classes()
			.that(TEST_CLASSES).and(inSuite(INTEGRATION))
			.should().haveSimpleNameEndingWith("IntegrationTest")
			.allowEmptyShould(true)
			.because(BECAUSE);

	@ArchTest
	static final ArchRule architectureTestsEndWithArchTest = classes()
			.that(TEST_CLASSES).and(inSuite(ARCHITECTURE))
			.should().haveSimpleNameEndingWith("ArchTest")
			.allowEmptyShould(true)
			.because(BECAUSE);

}
