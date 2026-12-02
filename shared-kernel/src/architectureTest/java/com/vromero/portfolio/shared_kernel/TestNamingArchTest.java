package com.vromero.portfolio.shared_kernel;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.vromero.portfolio.shared_kernel.architecture.TestNamingArchRules;
import com.vromero.portfolio.shared_kernel.architecture.ImportOptions;

@AnalyzeClasses(packages = "com.vromero.portfolio.shared_kernel", importOptions = ImportOptions.TestCode.class)
class TestNamingArchTest {

	@ArchTest
	static final ArchTests rules = ArchTests.in(TestNamingArchRules.class);

}
