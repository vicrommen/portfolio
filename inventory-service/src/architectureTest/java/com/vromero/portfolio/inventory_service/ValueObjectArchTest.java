package com.vromero.portfolio.inventory_service;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.vromero.portfolio.shared_kernel.architecture.ValueObjectArchRules;
import com.vromero.portfolio.shared_kernel.architecture.ImportOptions;

/**
 * Applies the platform's shared value object rules (ADR-0016, ADR-0025), defined in the shared kernel, to this microservice.
 */
@AnalyzeClasses(packages = "com.vromero.portfolio.inventory_service", importOptions = ImportOptions.ProductionCode.class)
class ValueObjectArchTest {

	@ArchTest
	static final ArchTests rules = ArchTests.in(ValueObjectArchRules.class);

}
