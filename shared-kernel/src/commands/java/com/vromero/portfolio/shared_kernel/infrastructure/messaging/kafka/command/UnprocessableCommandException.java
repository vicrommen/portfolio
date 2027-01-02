package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.UnprocessableMessageException;

/**
 * Raised when a message cannot be processed as a command: it cannot be read, this service does not process its
 * type, or the topic for its reply does not exist. Trying again gives the same result, so it is never retried. Its issuer gets no reply, since the message may
 * not even tell where to send it.
 */
public class UnprocessableCommandException extends UnprocessableMessageException {

	public UnprocessableCommandException(String message) {
		super(message);
	}

	public UnprocessableCommandException(String message, Throwable cause) {
		super(message, cause);
	}

}
