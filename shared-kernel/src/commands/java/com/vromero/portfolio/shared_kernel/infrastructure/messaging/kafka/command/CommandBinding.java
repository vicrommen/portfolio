package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;

/**
 * Connects one version of a command, as its issuers send it, with the {@link CommandProcessor} of the application
 * that processes it. Each binding is a Spring bean, found by the type of its command, so a new command is received
 * by declaring its binding.
 *
 * @param <P> the payload of the message
 * @param <C> the payload of the command in the application
 */
public interface CommandBinding<P, C> {

	/** The type of the command, version included: for example, {@code reserve-stock.v1}. */
	String commandType();

	/** The class that the payload of the message is read into. */
	Class<P> payloadType();

	/**
	 * Converts the payload of the message into the one that the application processes.
	 *
	 * @throws UnprocessableCommandException if it cannot be converted
	 */
	C toCommand(P payload);

	CommandProcessor<C> processor();

}
