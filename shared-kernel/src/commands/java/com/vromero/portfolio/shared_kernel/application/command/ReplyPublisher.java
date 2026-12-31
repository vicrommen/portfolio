package com.vromero.portfolio.shared_kernel.application.command;

/**
 * Port to the issuers of the commands, which receive the {@link Reply} of each one.
 * <p>
 * Called in the transaction that processes the command: the reply is published only if its changes are committed.
 */
public interface ReplyPublisher {

	void publish(Reply reply);

}
