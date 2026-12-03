package com.vromero.portfolio.shared_kernel;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.vromero.portfolio.shared_kernel.architecture.ImportOptions;
import com.vromero.portfolio.shared_kernel.architecture.ValueObjectArchRules;

@AnalyzeClasses(packages = "com.vromero.portfolio.shared_kernel", importOptions = ImportOptions.ProductionCode.class)
class ValueObjectArchTest {

	@ArchTest
	static final ArchTests rules = ArchTests.in(ValueObjectArchRules.class);

}
