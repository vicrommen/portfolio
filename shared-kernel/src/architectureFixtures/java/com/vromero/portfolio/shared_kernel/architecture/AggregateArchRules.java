package com.vromero.portfolio.shared_kernel.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import java.util.Optional;

import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMember;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/**
 * Aggregate rules (ADR-0028), shared by every Java project of the platform. Apply them with
 * {@code ArchTests.in(AggregateArchRules.class)} on the production code
 * ({@link ImportOptions.ProductionCode}).
 */
public final class AggregateArchRules {

	private static final String AGGREGATE = "com.vromero.portfolio.shared_kernel.domain.Aggregate";

	/** Suffix that RecordBuilder adds to the name of the record to name its generated builder. */
	private static final String BUILDER_SUFFIX = "Builder";

	@ArchTest
	public static final ArchRule aggregateBuildersAreOnlyUsedByTheirAggregate = classes()
			.should(onlyUseTheBuilderOfAnAggregateFromThatAggregate())
			.because("an aggregate only changes through its operations, so only the aggregate itself uses the "
					+ "builder and the withers that RecordBuilder generates for it (ADR-0028)");

	private AggregateArchRules() {
	}

	private static ArchCondition<JavaClass> onlyUseTheBuilderOfAnAggregateFromThatAggregate() {
		return new ArchCondition<>("only use the generated builder of an aggregate from that aggregate") {

			@Override
			public void check(JavaClass origin, ConditionEvents events) {
				for (JavaAccess<?> access : origin.getAccessesFromSelf()) {
					aggregateBuiltBy(declaringClass(access.getTarget()))
							.filter(aggregate -> !isAggregateOrItsBuilder(origin, aggregate))
							.ifPresent(aggregate -> events.add(SimpleConditionEvent.violated(access,
									access.getDescription() + ", but the builder of " + aggregate
											+ " is only used by " + aggregate)));
				}
			}

		};
	}

	/**
	 * The class that declares the accessed member. A wither called on the aggregate is declared by the
	 * {@code With} interface of the builder, although the call names the aggregate as its owner.
	 */
	private static JavaClass declaringClass(AccessTarget target) {
		return target.resolveMember().map(JavaMember::getOwner).orElse(target.getOwner());
	}

	/**
	 * The name of the aggregate whose generated builder declares the class, if any: the builder of an
	 * aggregate is the top-level class named after it with the {@code Builder} suffix, in the same
	 * package, which depends on it. RecordBuilder annotations are not kept in the compiled classes, so
	 * the builder is found by its name.
	 */
	private static Optional<String> aggregateBuiltBy(JavaClass javaClass) {
		JavaClass builder = topLevelClassOf(javaClass);
		if (!builder.getName().endsWith(BUILDER_SUFFIX)) {
			return Optional.empty();
		}
		String aggregate = builder.getName().substring(0, builder.getName().length() - BUILDER_SUFFIX.length());
		return builder.getDirectDependenciesFromSelf().stream()
				.map(dependency -> dependency.getTargetClass())
				.filter(target -> target.getName().equals(aggregate) && target.isAssignableTo(AGGREGATE))
				.findAny()
				.map(JavaClass::getName);
	}

	private static boolean isAggregateOrItsBuilder(JavaClass origin, String aggregate) {
		String topLevelName = topLevelClassOf(origin).getName();
		return topLevelName.equals(aggregate) || topLevelName.equals(aggregate + BUILDER_SUFFIX);
	}

	private static JavaClass topLevelClassOf(JavaClass javaClass) {
		JavaClass topLevel = javaClass;
		while (topLevel.getEnclosingClass().isPresent()) {
			topLevel = topLevel.getEnclosingClass().get();
		}
		return topLevel;
	}

}
