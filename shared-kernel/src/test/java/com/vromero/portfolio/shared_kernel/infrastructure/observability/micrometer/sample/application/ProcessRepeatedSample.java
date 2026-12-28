package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer.sample.application;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageType;

/** A use case that always receives a message already processed, for the tests of the observation of the use cases. */
@Service
public class ProcessRepeatedSample {

	public void process(UUID messageId) {
		throw new MessageAlreadyProcessedException(messageId, MessageType.EVENT);
	}

}
