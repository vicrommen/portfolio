package com.vromero.portfolio.inventory_service;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.vromero.portfolio.shared_kernel.architecture.TestNamingArchRules;
import com.vromero.portfolio.shared_kernel.architecture.ImportOptions;

/**
 * Applies the platform's shared test naming rules (ADR-0024), defined in the shared kernel, to this microservice.
 */
@AnalyzeClasses(packages = "com.vromero.portfolio.inventory_service", importOptions = ImportOptions.TestCode.class)
class TestNamingArchTest {

	@ArchTest
	static final ArchTests rules = ArchTests.in(TestNamingArchRules.class);

}
