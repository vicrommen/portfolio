package com.vromero.portfolio.shared_kernel.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Test class suffix of each test suite (ADR-0022, ADR-0024), shared by every Java project of the
 * platform. Apply them with {@code ArchTests.in(TestNamingArchRules.class)} on the compiled test
 * classes ({@link ImportOptions.TestCode}). Suites a project does not have are simply empty.
 */
public final class TestNamingArchRules {

	private static final String BECAUSE = "each kind of test has its own suffix and suite (ADR-0022, ADR-0024)";

	private static final String JUPITER = "org.junit.jupiter.api.";

	/** Annotations that make a method a JUnit test. */
	private static final Set<String> TEST_ANNOTATIONS = Set.of(
			ClassNames.existing(JUPITER + "Test"),
			ClassNames.existing(JUPITER + "RepeatedTest"),
			ClassNames.existing(JUPITER + "TestFactory"),
			ClassNames.existing(JUPITER + "TestTemplate"),
			ClassNames.existing("org.junit.jupiter.params.ParameterizedTest"));

	/** A concrete, top-level class that declares JUnit tests or ArchUnit rules. */
	private static final DescribedPredicate<JavaClass> TEST_CLASSES = DescribedPredicate.describe("test classes",
			javaClass -> javaClass.isTopLevelClass()
					&& !javaClass.getModifiers().contains(JavaModifier.ABSTRACT)
					&& declaresTests(javaClass));

	@ArchTest
	public static final ArchRule unitTestsEndWithTest = classes()
			.that(TEST_CLASSES).and(inSuite(ImportOptions.UNIT_SUITE))
			.should().haveSimpleNameEndingWith("Test")
			.andShould().haveSimpleNameNotEndingWith("ContractTest")
			.andShould().haveSimpleNameNotEndingWith("IntegrationTest")
			.andShould().haveSimpleNameNotEndingWith("EndToEndTest")
			.andShould().haveSimpleNameNotEndingWith("ArchTest")
			.allowEmptyShould(true)
			.because(BECAUSE);

	@ArchTest
	public static final ArchRule contractTestsEndWithContractTest = classes()
			.that(TEST_CLASSES).and(inSuite(ImportOptions.CONTRACT_SUITE))
			.should().haveSimpleNameEndingWith("ContractTest")
			.allowEmptyShould(true)
			.because(BECAUSE);

	@ArchTest
	public static final ArchRule integrationTestsEndWithIntegrationTest = classes()
			.that(TEST_CLASSES).and(inSuite(ImportOptions.INTEGRATION_SUITE))
			.should().haveSimpleNameEndingWith("IntegrationTest")
			.allowEmptyShould(true)
			.because(BECAUSE);

	@ArchTest
	public static final ArchRule endToEndTestsEndWithEndToEndTest = classes()
			.that(TEST_CLASSES).and(inSuite(ImportOptions.END_TO_END_SUITE))
			.should().haveSimpleNameEndingWith("EndToEndTest")
			.allowEmptyShould(true)
			.because(BECAUSE);

	@ArchTest
	public static final ArchRule architectureTestsEndWithArchTest = classes()
			.that(TEST_CLASSES).and(inSuite(ImportOptions.ARCHITECTURE_SUITE))
			.should().haveSimpleNameEndingWith("ArchTest")
			// Never empty: the architecture tests applying these rules are in this suite. An empty
			// result means the test classes were not imported, which must fail instead of passing.
			.allowEmptyShould(false)
			.because(BECAUSE);

	private TestNamingArchRules() {
	}

	private static DescribedPredicate<JavaClass> inSuite(String suite) {
		return DescribedPredicate.describe("in the " + suite + " suite",
				javaClass -> javaClass.getSource()
						.map(source -> source.getUri().toString().contains(ImportOptions.classesDirectory(suite)))
						.orElse(false));
	}

	private static boolean declaresTests(JavaClass javaClass) {
		boolean junitTests = javaClass.getMethods().stream()
				.anyMatch(method -> method.getAnnotations().stream()
						.anyMatch(annotation -> isTestAnnotation(annotation.getRawType().getName())));
		boolean archRules = javaClass.getFields().stream()
				.anyMatch(field -> field.isAnnotatedWith(ArchTest.class));
		return junitTests || archRules;
	}

	private static boolean isTestAnnotation(String name) {
		return TEST_ANNOTATIONS.contains(name);
	}

}
