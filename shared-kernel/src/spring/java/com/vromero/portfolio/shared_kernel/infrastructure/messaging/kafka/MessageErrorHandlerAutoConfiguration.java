package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.util.backoff.ExponentialBackOff;

import com.vromero.portfolio.shared_kernel.domain.DomainException;

/**
 * What the listeners do with a message, an event or a command, whose processing fails. Spring Boot applies the
 * error handler to every one of them. A rejected command is not a failure, and never gets here.
 * <ul>
 * <li>A message that will always fail, because it cannot be read or the domain rejects it, is sent to the
 * dead letter queue without retrying it, and the next one is processed.</li>
 * <li>After a temporary failure, such as the database being down or a version conflict, the message is retried
 * until it is processed: it is a valid one, and it only has to wait.</li>
 * <li>After any other failure, such as an error of the code, it is retried a few times, and then sent to the
 * queue, so that it does not stop its partition forever.</li>
 * </ul>
 * Each retry waits longer than the last one. The messages behind it in its partition wait for it, and those of
 * the other partitions that the same consumer reads are delayed (ADR-0116).
 * <p>
 * Loaded by every microservice that requires the {@code spring} feature of the shared kernel and has Spring Kafka. A
 * microservice can still declare its own error handler, which takes precedence.
 */
@AutoConfiguration(afterName = "org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration")
@ConditionalOnClass(name = "org.springframework.kafka.core.KafkaTemplate")
public class MessageErrorHandlerAutoConfiguration {

	private static final Logger log = LoggerFactory.getLogger(MessageErrorHandlerAutoConfiguration.class);

	private static final Duration FIRST_RETRY = Duration.ofSeconds(1);
	private static final Duration LONGEST_WAIT = Duration.ofMinutes(1);
	/** About half a minute in total: 1, 2, 4, 8 and 16 seconds. */
	private static final int RETRIES = 5;

	/**
	 * The database cannot be reached, or rejects the operation for a reason that goes away on its own, such as a
	 * version conflict with another transaction.
	 */
	private static final Set<Class<? extends Exception>> TEMPORARY_FAILURES = Set.of(
			CannotCreateTransactionException.class, DataAccessResourceFailureException.class,
			TransientDataAccessException.class, RecoverableDataAccessException.class);

	/** Header with the id of a message, of an event or a command. */
	private static final String ID = "id";

	/** Lets Kafka choose the partition by the key, so the messages with the same key stay together. */
	private static final int BY_KEY = -1;

	@Bean
	@ConditionalOnMissingBean
	@ConditionalOnBean(KafkaTemplate.class)
	CommonErrorHandler messageErrorHandler(KafkaTemplate<?, ?> kafkaTemplate,
			@Value("${spring.kafka.consumer.group-id}") String consumer) {
		DeadLetterPublishingRecoverer deadLetterQueue = new DeadLetterPublishingRecoverer(kafkaTemplate,
				(message, exception) -> new TopicPartition(deadLetterQueueOf(message.topic(), consumer), BY_KEY));
		ExponentialBackOff untilProcessed = new ExponentialBackOff(FIRST_RETRY.toMillis(), 2);
		untilProcessed.setMaxInterval(LONGEST_WAIT.toMillis());
		ExponentialBackOff aFewTimes = new ExponentialBackOff(FIRST_RETRY.toMillis(), 2);
		aFewTimes.setMaxAttempts(RETRIES);

		DefaultErrorHandler errorHandler = new DefaultErrorHandler(loggedOnceSentTo(deadLetterQueue, consumer),
				aFewTimes);
		errorHandler.setBackOffFunction(
				(message, exception) -> isTemporary(exception) ? untilProcessed : aFewTimes);
		errorHandler.addNotRetryableExceptions(UnprocessableMessageException.class, DomainException.class);
		return errorHandler;
	}

	/**
	 * Sends the message to its dead letter queue and then logs it, with the stack trace of the failure: nothing
	 * else tells that it was not processed. If it cannot be sent, it is not logged as if it had been, and it is
	 * processed again. The payload is not logged, since it may carry personal data.
	 */
	private static ConsumerRecordRecoverer loggedOnceSentTo(DeadLetterPublishingRecoverer deadLetterQueue,
			String consumer) {
		return (message, exception) -> {
			deadLetterQueue.accept(message, exception);
			log.error("Message {} of {}, with key {}, in partition {} and offset {}, not processed: sent to {}",
					idOf(message), message.topic(), message.key(), message.partition(), message.offset(),
					deadLetterQueueOf(message.topic(), consumer), exception);
		};
	}

	/** The id of the message, or {@code null} if it has none, which may be why it failed. */
	private static String idOf(ConsumerRecord<?, ?> message) {
		Header id = message.headers().lastHeader(ID);
		return id == null || id.value() == null ? null : new String(id.value(), StandardCharsets.UTF_8);
	}

	/** Whether the failure, or any of its causes, goes away on its own. */
	private static boolean isTemporary(Throwable failure) {
		return Stream.iterate(failure, Objects::nonNull, Throwable::getCause)
				.anyMatch(cause -> TEMPORARY_FAILURES.stream().anyMatch(type -> type.isInstance(cause)));
	}

	/**
	 * Each consumer has its own queue for each topic it reads, named after both. A topic of its own, such as that
	 * of its commands, is already named after the consumer.
	 */
	private static String deadLetterQueueOf(String topic, String consumer) {
		return topic.startsWith(consumer + ".") ? topic + ".dlq" : consumer + "." + topic + ".dlq";
	}

}
