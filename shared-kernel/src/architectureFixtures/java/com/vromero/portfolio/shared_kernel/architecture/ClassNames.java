package com.vromero.portfolio.shared_kernel.architecture;

/**
 * Names of the classes that the rules refer to as text. The architecture fixtures do not depend on
 * the code they check (ADR-0017), so a rule can only name a class, and a name that no longer exists
 * would make the rule match nothing and pass silently. Every name is checked when the rules are
 * loaded instead: a missing class fails the architecture suite with a message that names it.
 */
final class ClassNames {

	private ClassNames() {
	}

	/**
	 * The given fully qualified name, once checked that the class exists on the classpath of the
	 * architecture suite.
	 *
	 * @throws IllegalStateException if there is no class with that name
	 */
	static String existing(String name) {
		try {
			Class.forName(name, false, ClassNames.class.getClassLoader());
			return name;
		}
		catch (ClassNotFoundException exception) {
			throw new IllegalStateException("The architecture rules refer to " + name
					+ ", which does not exist: update its name in the rule that uses it", exception);
		}
	}

}
