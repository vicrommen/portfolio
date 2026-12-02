package com.vromero.portfolio.order_service;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;

/**
 * Identifies test classes and the test suite they belong to (ADR-0022), from the compiled classes
 * of every suite.
 */
final class TestSuites {

	static final String UNIT = "test";
	static final String INTEGRATION = "integrationTest";
	static final String ARCHITECTURE = "architectureTest";

	private static final String TEST_ANNOTATIONS_PACKAGE = "org.junit.jupiter.api.";

	private TestSuites() {
	}

	/** A concrete, top-level class that declares JUnit tests or ArchUnit rules. */
	static final DescribedPredicate<JavaClass> TEST_CLASSES = DescribedPredicate.describe("test classes",
			javaClass -> javaClass.isTopLevelClass()
					&& !javaClass.getModifiers().contains(JavaModifier.ABSTRACT)
					&& declaresTests(javaClass));

	static DescribedPredicate<JavaClass> inSuite(String suite) {
		return DescribedPredicate.describe("in the " + suite + " suite",
				javaClass -> javaClass.getSource()
						.map(source -> source.getUri().toString().contains("/build/classes/java/" + suite + "/"))
						.orElse(false));
	}

	private static boolean declaresTests(JavaClass javaClass) {
		boolean junitTests = javaClass.getMethods().stream()
				.anyMatch(method -> method.getAnnotations().stream()
						.anyMatch(annotation -> isTestAnnotation(annotation.getRawType().getName())));
		boolean archRules = javaClass.getFields().stream()
				.anyMatch(field -> field.isAnnotatedWith("com.tngtech.archunit.junit.ArchTest"));
		return junitTests || archRules;
	}

	private static boolean isTestAnnotation(String name) {
		return name.equals(TEST_ANNOTATIONS_PACKAGE + "Test")
				|| name.equals(TEST_ANNOTATIONS_PACKAGE + "RepeatedTest")
				|| name.equals(TEST_ANNOTATIONS_PACKAGE + "TestFactory")
				|| name.equals(TEST_ANNOTATIONS_PACKAGE + "TestTemplate")
				|| name.equals("org.junit.jupiter.params.ParameterizedTest");
	}

	/** Imports only the compiled classes of the test suites. */
	static final class TestCode implements ImportOption {

		@Override
		public boolean includes(Location location) {
			return location.contains("/build/classes/java/")
					&& !location.contains("/build/classes/java/main/")
					&& !location.contains("/build/classes/java/testFixtures/");
		}

	}

}
