package com.vromero.portfolio.shared_kernel.application.command;

/**
 * The result of a command, for its issuer. Every command that is processed has one, and only one.
 */
public sealed interface Reply {

	/** The command that is replied to. */
	Command<?> command();

	/** What the command asked for was done. */
	record Succeeded(Command<?> command) implements Reply {
	}

	/**
	 * The command was not carried out, and nothing changed, because the business rules do not allow it.
	 *
	 * @param code stable, machine-readable code of the reason, the one of its domain exception
	 * @param message the reason, for a person to read
	 */
	record Rejected(Command<?> command, String code, String message) implements Reply {
	}

}
