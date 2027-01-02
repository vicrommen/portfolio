package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka;

/**
 * Raised when a message cannot be processed, whatever the state of the service: for example, it cannot be read.
 * Trying again gives the same result, so it is never retried (ADR-0116). Each kind of message has its own subclass.
 */
public abstract class UnprocessableMessageException extends RuntimeException {

	protected UnprocessableMessageException(String message) {
		super(message);
	}

	protected UnprocessableMessageException(String message, Throwable cause) {
		super(message, cause);
	}

}
