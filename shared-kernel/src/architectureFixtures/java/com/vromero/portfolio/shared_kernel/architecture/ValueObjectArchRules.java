package com.vromero.portfolio.shared_kernel.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import java.util.Optional;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Value object rules (ADR-0016, ADR-0025), shared by every Java project of the platform. Apply them
 * with {@code ArchTests.in(ValueObjectArchRules.class)} on the production code
 * ({@link ImportOptions.ProductionCode}).
 */
public final class ValueObjectArchRules {

	private static final String DOMAIN = "com.vromero.portfolio.shared_kernel.domain.";
	private static final String VALUE = ClassNames.existing(DOMAIN + "Value");
	private static final String MONEY = ClassNames.existing(DOMAIN + "money.Money");
	private static final String VALUE_OBJECT_NAME = ClassNames.existing(DOMAIN + "ValueObjectName");
	private static final String SHORT_TEXT = ClassNames.existing(DOMAIN + "text.ShortText");
	private static final String MEDIUM_TEXT = ClassNames.existing(DOMAIN + "text.MediumText");
	private static final String LONG_TEXT = ClassNames.existing(DOMAIN + "text.LongText");

	/** Concrete, top-level classes that extend {@code Value} or {@code Money}, directly or indirectly. */
	private static final DescribedPredicate<JavaClass> VALUE_OBJECTS = DescribedPredicate.describe(
			"value objects",
			javaClass -> javaClass.isTopLevelClass()
					&& !javaClass.getModifiers().contains(JavaModifier.ABSTRACT)
					&& (javaClass.isAssignableTo(VALUE) || javaClass.isAssignableTo(MONEY)));

	/** Concrete, top-level classes that extend {@code Value<String>}, directly or indirectly. */
	private static final DescribedPredicate<JavaClass> STRING_VALUE_OBJECTS = DescribedPredicate.describe(
			"string value objects",
			javaClass -> javaClass.isTopLevelClass()
					&& !javaClass.getModifiers().contains(JavaModifier.ABSTRACT)
					&& extendsStringValue(javaClass));

	@ArchTest
	public static final ArchRule stringValueObjectsHaveABoundedSize = classes()
			.that().resideInAPackage("..domain..").and(STRING_VALUE_OBJECTS)
			.should().beAssignableTo(SHORT_TEXT)
			.orShould().beAssignableTo(MEDIUM_TEXT)
			.orShould().beAssignableTo(LONG_TEXT)
			.allowEmptyShould(true)
			.because("every string value object declares a standard text size (ADR-0025)");

	@ArchTest
	public static final ArchRule valueObjectsDeclareTheirPublicName = classes()
			.that().resideInAPackage("..domain..").and(VALUE_OBJECTS)
			.should().beAnnotatedWith(VALUE_OBJECT_NAME)
			.allowEmptyShould(true)
			.because("error messages use the public name of each value object, never its class name (ADR-0027)");

	private ValueObjectArchRules() {
	}

	/** Whether {@code Value<String>} is in the superclass chain of the class. */
	private static boolean extendsStringValue(JavaClass javaClass) {
		Optional<JavaType> superclass = javaClass.getSuperclass();
		while (superclass.isPresent()) {
			JavaType type = superclass.get();
			JavaClass erasure = type.toErasure();
			if (erasure.getName().equals(VALUE)) {
				return type instanceof JavaParameterizedType parameterized
						&& parameterized.getActualTypeArguments().size() == 1
						&& parameterized.getActualTypeArguments().getFirst().toErasure().getName()
								.equals(String.class.getName());
			}
			superclass = erasure.getSuperclass();
		}
		return false;
	}

}
