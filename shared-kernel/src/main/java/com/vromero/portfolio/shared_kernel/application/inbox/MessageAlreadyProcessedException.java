package com.vromero.portfolio.shared_kernel.application.inbox;

import java.util.UUID;

/**
 * Raised when a message that was already processed is registered in the {@link Inbox} again. It rolls back the
 * transaction, so a repeated message never changes anything. It is not a failure of the message: whoever
 * received it discards it instead of retrying it.
 * <p>
 * Not a domain exception: that a message is delivered twice is no concern of the business model.
 */
public class MessageAlreadyProcessedException extends RuntimeException {

	private final UUID messageId;
	private final MessageType type;

	public MessageAlreadyProcessedException(UUID messageId, MessageType type) {
		super("Message " + messageId + " of type " + type + " was already processed");
		this.messageId = messageId;
		this.type = type;
	}

	public UUID messageId() {
		return messageId;
	}

	public MessageType type() {
		return type;
	}

}
