package com.vromero.portfolio.shared_kernel.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Value object rules (ADR-0016, ADR-0025), shared by every Java project of the platform. Apply them
 * with {@code ArchTests.in(ValueObjectArchRules.class)} on the production code
 * ({@link ImportOptions.ProductionCode}).
 */
public final class ValueObjectArchRules {

	private static final String TEXT = "com.vromero.portfolio.shared_kernel.domain.Text";
	private static final String TEXT_SIZE = "com.vromero.portfolio.shared_kernel.domain.TextSize";

	/** Records with at least one {@code String} component. */
	private static final DescribedPredicate<JavaClass> STRING_RECORDS = DescribedPredicate.describe(
			"records with a String component",
			javaClass -> javaClass.getRawSuperclass()
					.map(superclass -> superclass.getName().equals("java.lang.Record"))
					.orElse(false)
					&& javaClass.getFields().stream()
							.anyMatch(field -> !field.getModifiers().contains(JavaModifier.STATIC)
									&& field.getRawType().getName().equals(String.class.getName())));

	@ArchTest
	public static final ArchRule stringValueObjectsDeclareTextSize = classes()
			.that().resideInAPackage("..domain..").and(STRING_RECORDS)
			.should().callMethod(TEXT, "require", Class.class.getName(), String.class.getName(), TEXT_SIZE)
			.allowEmptyShould(true)
			.because("every string value object declares its text size through Text.require (ADR-0025)");

	private ValueObjectArchRules() {
	}

}
