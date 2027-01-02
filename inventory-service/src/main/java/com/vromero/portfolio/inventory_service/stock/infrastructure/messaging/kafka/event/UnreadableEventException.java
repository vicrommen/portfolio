package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event;

import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.UnprocessableMessageException;

/**
 * Raised when a message cannot be read as an event: it has no id or name, or its payload is not the expected
 * one. Reading it again gives the same result, so it is never retried.
 */
class UnreadableEventException extends UnprocessableMessageException {

	UnreadableEventException(String message) {
		super(message);
	}

	UnreadableEventException(String message, Throwable cause) {
		super(message, cause);
	}

}
