package com.vromero.portfolio.shared_kernel.application.inbox;

import java.util.UUID;

/**
 * Port to the messages that a microservice has already processed. Messages are delivered at least once, so
 * whoever processes one registers it, which fails if it was already registered.
 * <p>
 * Called in the transaction that processes the message: the message is registered only if its changes are
 * committed, so one whose processing fails can be processed again. In the same way, the changes of a repeated
 * message are rolled back, even if the caller catches the exception inside the transaction.
 */
public interface Inbox {

	/**
	 * Registers the message as processed, in the current transaction. If another transaction is processing
	 * the same message, waits for it to end.
	 *
	 * @throws MessageAlreadyProcessedException if the message was already processed
	 */
	void register(UUID messageId, MessageType type);

}
