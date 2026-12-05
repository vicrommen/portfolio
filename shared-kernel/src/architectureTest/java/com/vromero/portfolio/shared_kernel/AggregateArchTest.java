package com.vromero.portfolio.shared_kernel;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.vromero.portfolio.shared_kernel.architecture.AggregateArchRules;
import com.vromero.portfolio.shared_kernel.architecture.ImportOptions;

@AnalyzeClasses(packages = "com.vromero.portfolio.shared_kernel", importOptions = ImportOptions.ProductionCode.class)
class AggregateArchTest {

	@ArchTest
	static final ArchTests rules = ArchTests.in(AggregateArchRules.class);

}
