package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

/**
 * The payload of one version of a command, as its issuers send it.
 *
 * @param <C> the payload of the command in the application
 */
public interface CommandPayload<C> {

	/**
	 * Converts this payload into the one that the application processes.
	 *
	 * @throws UnprocessableCommandException if it cannot be converted
	 */
	C toCommand();

}
