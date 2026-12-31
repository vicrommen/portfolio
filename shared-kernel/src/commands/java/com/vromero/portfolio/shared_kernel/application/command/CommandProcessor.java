package com.vromero.portfolio.shared_kernel.application.command;

/**
 * Processes one kind of command, by calling its use case.
 * <p>
 * Called by {@link CommandExecutor}, which has already registered the command in the inbox, in the transaction of
 * the use case, and publishes the reply. The processor does neither: if it ends, the command succeeded, and if the
 * domain rejects it, the exception is turned into the reply.
 *
 * @param <C> the payload of the command
 */
@FunctionalInterface
public interface CommandProcessor<C> {

	void process(C payload);

}
