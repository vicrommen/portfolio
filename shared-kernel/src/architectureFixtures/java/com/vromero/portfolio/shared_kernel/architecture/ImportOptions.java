package com.vromero.portfolio.shared_kernel.architecture;

import java.util.List;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;

/**
 * Selects which compiled classes an architecture test analyzes, based on the Gradle output folder
 * of each source set (ADR-0022).
 */
public final class ImportOptions {

	static final String UNIT_SUITE = "test";
	static final String CONTRACT_SUITE = "contractTest";
	static final String INTEGRATION_SUITE = "integrationTest";
	static final String END_TO_END_SUITE = "endToEndTest";
	static final String ARCHITECTURE_SUITE = "architectureTest";

	private static final String CLASSES_ROOT = "/build/classes/java/";

	private static final List<String> TEST_SUITES = List.of(UNIT_SUITE, CONTRACT_SUITE, INTEGRATION_SUITE,
			END_TO_END_SUITE, ARCHITECTURE_SUITE);

	private ImportOptions() {
	}

	static String classesDirectory(String sourceSet) {
		return CLASSES_ROOT + sourceSet + "/";
	}

	/**
	 * Only the production classes ({@code src/main}). Depending on the task, they are on the classpath
	 * as a classes folder or as the project's jar, so every other source set output and every
	 * fixtures jar is excluded instead.
	 */
	public static final class ProductionCode implements ImportOption {

		@Override
		public boolean includes(Location location) {
			if (location.contains(CLASSES_ROOT)) {
				return location.contains(classesDirectory("main"));
			}
			return !location.contains("-fixtures");
		}

	}

	/** Only the classes of the test suites, without production code or fixtures. */
	public static final class TestCode implements ImportOption {

		@Override
		public boolean includes(Location location) {
			return TEST_SUITES.stream().anyMatch(suite -> location.contains(classesDirectory(suite)));
		}

	}

}
