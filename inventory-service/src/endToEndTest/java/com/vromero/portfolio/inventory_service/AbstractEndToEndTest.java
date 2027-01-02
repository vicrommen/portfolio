package com.vromero.portfolio.inventory_service;

import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.vromero.portfolio.inventory_service.utils.containers.ContainerImages;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventReader;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxReplyReader;
import com.vromero.portfolio.shared_kernel.utils.mothers.security.AccessTokenMother;
import com.vromero.portfolio.shared_kernel.utils.security.JwksServer;

/**
 * Base class for end-to-end tests (ADR-0051): the whole service on a random port, called through its
 * HTTP API by {@link #client} as a new user, or by {@link #anonymousClient} without authentication,
 * with its own infrastructure in shared singleton containers (ADR-0052).
 * External services, when the service calls any, are mocked.
 * <p>
 * The identity provider (Keycloak) is one of them: the access tokens are signed by
 * {@link AccessTokenMother}, and {@link JwksServer} serves their public keys to the service, which
 * validates them as in production.
 * <p>
 * The events and the commands of other services are another input of the service, like the requests to its API:
 * they are sent with {@link #sendAndAwait} to an embedded Kafka broker, which belongs to the Spring context and so is shared
 * by every test. Its topics are created with it, never by producing or consuming them.
 * <p>
 * The events published by the use cases are read from the outbox with {@link #outboxEventReader}, and the replies
 * to the commands with {@link #outboxReplyReader}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import({ OutboxEventReader.class, OutboxReplyReader.class })
@EmbeddedKafka(topics = { AbstractEndToEndTest.PRODUCT_EVENTS, AbstractEndToEndTest.PRODUCT_EVENTS_DLQ,
		AbstractEndToEndTest.COMMANDS, AbstractEndToEndTest.COMMANDS_DLQ, AbstractEndToEndTest.REPLIES },
		partitions = AbstractEndToEndTest.PARTITIONS, brokerProperties = "auto.create.topics.enable=false",
		bootstrapServersProperty = "spring.kafka.bootstrap-servers")
public abstract class AbstractEndToEndTest {

	/** Audience of the access tokens: the name of the service, as its configuration requires. */
	protected static final String AUDIENCE = "inventory-service";

	/** Consumer group of the service, as in its configuration. */
	private static final String CONSUMER_GROUP = "inventory-service";

	/** More than enough for a message that is not retried. */
	private static final Duration PROCESSING_TIMEOUT = Duration.ofSeconds(20);

	/** Topic of the events of the products, published by catalog-service. */
	protected static final String PRODUCT_EVENTS = "catalog-service.product.events";

	/** Dead letter queue of the events of the products that this service could not process. */
	protected static final String PRODUCT_EVENTS_DLQ = "inventory-service.catalog-service.product.events.dlq";

	/** Topic of the commands of other services to this one. */
	protected static final String COMMANDS = "inventory-service.commands";

	/** Dead letter queue of the commands that this service could not process. */
	protected static final String COMMANDS_DLQ = "inventory-service.commands.dlq";

	/** Topic of the replies to orchestration-service: it must exist for the commands to be processed. */
	protected static final String REPLIES = "orchestration-service.replies";

	/** The dead letter queue of each topic that the service reads. */
	private static final Map<String, String> DEAD_LETTER_QUEUES = Map.of(PRODUCT_EVENTS, PRODUCT_EVENTS_DLQ,
			COMMANDS, COMMANDS_DLQ);

	/** Partitions of each topic, as in their declarations (ADR-0087). */
	protected static final int PARTITIONS = 3;

	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(ContainerImages.POSTGRES);

	private static final JwksServer JWKS = JwksServer.start();

	static {
		Startables.deepStart(POSTGRES).join();
	}

	@DynamicPropertySource
	static void identityProvider(DynamicPropertyRegistry registry) {
		registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> AccessTokenMother.ISSUER);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", JWKS::jwkSetUri);
	}

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EmbeddedKafkaBroker kafka;

	@Autowired
	private KafkaTemplate<String, String> kafkaTemplate;

	/**
	 * Sends the message as another service does, and waits until this one has processed it, whatever the
	 * result: its consumer has committed the offset after the message.
	 */
	protected void sendAndAwait(ProducerRecord<String, String> message) {
		RecordMetadata sent = kafkaTemplate.send(message).join().getRecordMetadata();
		TopicPartition partition = new TopicPartition(sent.topic(), sent.partition());
		try (Admin admin = Admin.create(Map.of("bootstrap.servers", kafka.getBrokersAsString()))) {
			await().atMost(PROCESSING_TIMEOUT).until(() -> {
				OffsetAndMetadata committed = admin.listConsumerGroupOffsets(CONSUMER_GROUP)
						.partitionsToOffsetAndMetadata().get().get(partition);
				return committed != null && committed.offset() > sent.offset();
			});
		}
	}

	/** The messages in the dead letter queue of the topic of the given one, with the same id. */
	protected List<ConsumerRecord<String, String>> deadLettersOf(ProducerRecord<String, String> message) {
		String deadLetterQueue = DEAD_LETTER_QUEUES.get(message.topic());
		List<TopicPartition> partitions = IntStream.range(0, PARTITIONS)
				.mapToObj(partition -> new TopicPartition(deadLetterQueue, partition)).toList();
		List<ConsumerRecord<String, String>> deadLetters = new ArrayList<>();
		try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(
				Map.of("bootstrap.servers", kafka.getBrokersAsString()), new StringDeserializer(),
				new StringDeserializer())) {
			consumer.assign(partitions);
			consumer.seekToBeginning(partitions);
			Map<TopicPartition, Long> ends = consumer.endOffsets(partitions);
			while (partitions.stream().anyMatch(partition -> consumer.position(partition) < ends.get(partition))) {
				consumer.poll(Duration.ofMillis(100)).forEach(deadLetters::add);
			}
		}
		return deadLetters.stream()
				.filter(deadLetter -> Objects.equals(message.headers().lastHeader("id"),
						deadLetter.headers().lastHeader("id")))
				.toList();
	}

	/**
	 * Empties every table, except the history of the migrations (ADR-0052). Called before each test by
	 * the tests that need an empty database, such as those of searches, filters or counts: the other
	 * tests do not clean their data.
	 */
	protected void emptyTheDatabase() {
		List<String> tables = jdbcTemplate.queryForList("""
				SELECT tablename FROM pg_tables
				WHERE schemaname = current_schema() AND tablename <> 'flyway_schema_history'
				""", String.class);
		if (!tables.isEmpty()) {
			jdbcTemplate.execute("TRUNCATE TABLE " + String.join(", ", tables) + " CASCADE");
		}
	}

	/** Reader of the events stored in the outbox. */
	@Autowired
	protected OutboxEventReader outboxEventReader;

	/** Reader of the replies stored in the outbox. */
	@Autowired
	protected OutboxReplyReader outboxReplyReader;

	/** Client that sends no access token. */
	@Autowired
	protected RestTestClient anonymousClient;

	/**
	 * Client authenticated as a new user, with the role {@code USER}: every request sends the access
	 * token of a user created for the test. A request that sends its own token replaces it.
	 */
	protected RestTestClient client;

	@BeforeEach
	void authenticateAsANewUser() {
		String accessToken = AccessTokenMother.random(AUDIENCE);
		client = anonymousClient.mutate()
				.defaultHeaders(headers -> headers.setBearerAuth(accessToken))
				.build();
	}

}
