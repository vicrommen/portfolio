package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

/**
 * Raised when a message cannot be processed as a command: it cannot be read, or this service does not process its
 * type. Trying again gives the same result, so it is never retried. Its issuer gets no reply, since the message may
 * not even tell where to send it.
 */
public class UnprocessableCommandException extends RuntimeException {

	public UnprocessableCommandException(String message) {
		super(message);
	}

	public UnprocessableCommandException(String message, Throwable cause) {
		super(message, cause);
	}

}
