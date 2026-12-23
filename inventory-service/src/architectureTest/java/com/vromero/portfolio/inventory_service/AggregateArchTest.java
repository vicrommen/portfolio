package com.vromero.portfolio.inventory_service;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.vromero.portfolio.shared_kernel.architecture.AggregateArchRules;
import com.vromero.portfolio.shared_kernel.architecture.ImportOptions;

/**
 * Applies the platform's shared aggregate rules, defined in the shared kernel, to this microservice.
 */
@AnalyzeClasses(packages = "com.vromero.portfolio.inventory_service", importOptions = ImportOptions.ProductionCode.class)
class AggregateArchTest {

	@ArchTest
	static final ArchTests rules = ArchTests.in(AggregateArchRules.class);

}
