package com.vromero.portfolio.order_service.utils.assertions.order.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine2;
import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * Reusable assertions for the events of the order stored in the outbox ({@link OutboxEventEntity}).
 * Types, members and values are literals: they are the contract that consumers rely on (ADR-0051).
 */
public final class OrderOutboxEventAssertions {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private OrderOutboxEventAssertions() {
	}

	/** The only event of the order in the outbox records that it was placed ({@link #assertPlaced}). */
	public static void assertPublishedAsPlaced(Order expected, List<OutboxEventEntity> actual) {
		assertThat(actual).hasSize(1);
		assertPlaced(expected, actual.getFirst());
	}

	/**
	 * The event records that the order was placed: an {@code order.placed.v1} event of the order, that
	 * happened when it was created, and whose payload carries every part of the order: its id, its
	 * customer, its lines in the same order, its total and its shipping address.
	 */
	public static void assertPlaced(Order expected, OutboxEventEntity actual) {
		assertOfTheOrder(expected, "order.placed.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.createdAt().value());
		assertPayload("""
				{
				  "orderId": "%s",
				  "customerId": "%s",
				  "lines": [%s],
				  "total": %s,
				  "shippingAddress": %s,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), expected.customerId().value(),
				expected.lines().value().stream().map(OrderOutboxEventAssertions::line)
						.collect(Collectors.joining(", ")),
				money(expected.total()), address(expected.shippingAddress()), expected.createdAt().value()),
				actual);
	}

	/**
	 * The only event added to the outbox, from the events the order had before to the ones it has now,
	 * records that its shipping address changed ({@link #assertShippingAddressChanged}).
	 */
	public static void assertPublishedAsShippingAddressChanged(Order expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> actual) {
		List<OutboxEventEntity> added = added(before, actual);
		assertThat(added).hasSize(1);
		assertShippingAddressChanged(expected, added.getFirst());
	}

	/**
	 * The event records that the shipping address of the order changed: an
	 * {@code order.shipping-address-changed.v1} event of the order, that happened when it was last
	 * updated, and whose payload carries its id and its new address, with {@code null} for the optional
	 * parts it does not have.
	 */
	public static void assertShippingAddressChanged(Order expected, OutboxEventEntity actual) {
		assertOfTheOrder(expected, "order.shipping-address-changed.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "orderId": "%s",
				  "shippingAddress": %s,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), address(expected.shippingAddress()),
				expected.updatedAt().value()), actual);
	}

	/**
	 * The only event added to the outbox, from the events the order had before to the ones it has now,
	 * records that its cancellation was requested ({@link #assertCancellationRequested}).
	 */
	public static void assertPublishedAsCancellationRequested(Order expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> actual) {
		List<OutboxEventEntity> added = added(before, actual);
		assertThat(added).hasSize(1);
		assertCancellationRequested(expected, added.getFirst());
	}

	/**
	 * The event records that the cancellation of the order was requested: an
	 * {@code order.cancellation-requested.v1} event of the order, that happened when it was last updated,
	 * and whose payload carries its id and the reason of the cancellation.
	 */
	public static void assertCancellationRequested(Order expected, OutboxEventEntity actual) {
		assertOfTheOrder(expected, "order.cancellation-requested.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "orderId": "%s",
				  "cancellationReason": %s,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), text(expected.cancellationReason().value()),
				expected.updatedAt().value()), actual);
	}

	/**
	 * The only event added to the outbox, from the events the order had before to the ones it has now,
	 * records that it was confirmed ({@link #assertConfirmed}).
	 */
	public static void assertPublishedAsConfirmed(Order expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> actual) {
		List<OutboxEventEntity> added = added(before, actual);
		assertThat(added).hasSize(1);
		assertConfirmed(expected, added.getFirst());
	}

	/**
	 * The event records that the order was confirmed: an {@code order.confirmed.v1} event of the order,
	 * that happened when it was last updated, and whose payload carries its id.
	 */
	public static void assertConfirmed(Order expected, OutboxEventEntity actual) {
		assertOfTheOrder(expected, "order.confirmed.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "orderId": "%s",
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), expected.updatedAt().value()), actual);
	}

	/**
	 * The only event added to the outbox, from the events the order had before to the ones it has now,
	 * records that it was rejected ({@link #assertRejected}).
	 */
	public static void assertPublishedAsRejected(Order expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> actual) {
		List<OutboxEventEntity> added = added(before, actual);
		assertThat(added).hasSize(1);
		assertRejected(expected, added.getFirst());
	}

	/**
	 * The event records that the order was rejected: an {@code order.rejected.v1} event of the order,
	 * that happened when it was last updated, and whose payload carries its id and the reason.
	 */
	public static void assertRejected(Order expected, OutboxEventEntity actual) {
		assertOfTheOrder(expected, "order.rejected.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "orderId": "%s",
				  "rejectionReason": %s,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), text(expected.rejectionReason().value()),
				expected.updatedAt().value()), actual);
	}

	/**
	 * The only event added to the outbox, from the events the order had before to the ones it has now,
	 * records that it was cancelled ({@link #assertCancelled}).
	 */
	public static void assertPublishedAsCancelled(Order expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> actual) {
		List<OutboxEventEntity> added = added(before, actual);
		assertThat(added).hasSize(1);
		assertCancelled(expected, added.getFirst());
	}

	/**
	 * The event records that the order was cancelled: an {@code order.cancelled.v1} event of the order,
	 * that happened when it was last updated, and whose payload carries its id and the reason given when
	 * its cancellation was requested.
	 */
	public static void assertCancelled(Order expected, OutboxEventEntity actual) {
		assertOfTheOrder(expected, "order.cancelled.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "orderId": "%s",
				  "cancellationReason": %s,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), text(expected.cancellationReason().value()),
				expected.updatedAt().value()), actual);
	}

	/** An event of the given type of the order, with a version 4 id. */
	private static void assertOfTheOrder(Order expected, String expectedType, OutboxEventEntity actual) {
		assertThat(actual.getId().version()).isEqualTo(4);
		assertThat(actual.getAggregateType()).isEqualTo("order");
		assertThat(actual.getAggregateId()).isEqualTo(expected.id().value());
		assertThat(actual.getType()).isEqualTo(expectedType);
	}

	/** The payload is the expected JSON: the same members with the same values, in any order. */
	private static void assertPayload(String expectedJson, OutboxEventEntity actual) {
		assertThat(JSON.readTree(actual.getPayload())).isEqualTo(JSON.readTree(expectedJson));
	}

	/** The events that are not among the ones before. */
	private static List<OutboxEventEntity> added(List<OutboxEventEntity> before, List<OutboxEventEntity> actual) {
		Set<UUID> ids = before.stream().map(OutboxEventEntity::getId).collect(Collectors.toSet());
		return actual.stream().filter(event -> !ids.contains(event.getId())).toList();
	}

	/** A line of the order as JSON: the product, its unit price, the quantity and the total of the line. */
	private static String line(OrderLine line) {
		return """
				{
				  "productId": "%s",
				  "productName": %s,
				  "unitPrice": %s,
				  "quantity": %d,
				  "total": %s
				}
				""".formatted(line.productId().value(), text(line.productName().value()), money(line.unitPrice()),
				line.quantity().value(), money(line.total()));
	}

	/** An amount of money as JSON: its amount as text in plain notation and the code of its currency. */
	private static String money(Money money) {
		return """
				{ "amount": "%s", "currency": "%s" }
				""".formatted(money.amount().toPlainString(), money.currency().getCurrencyCode());
	}

	/** An address as JSON, with {@code null} for the optional parts it does not have. */
	private static String address(Address address) {
		return """
				{
				  "line1": %s,
				  "line2": %s,
				  "city": %s,
				  "region": %s,
				  "postalCode": %s,
				  "country": %s
				}
				""".formatted(text(address.line1().value()),
				text(ValueUtils.ofNullable(address.line2(), AddressLine2::value)), text(address.city().value()),
				text(ValueUtils.ofNullable(address.region(), Region::value)), text(address.postalCode().value()),
				text(address.country().code()));
	}

	/** The value as a JSON string, escaped, or {@code null}. */
	private static String text(String value) {
		return JSON.writeValueAsString(value);
	}

}
