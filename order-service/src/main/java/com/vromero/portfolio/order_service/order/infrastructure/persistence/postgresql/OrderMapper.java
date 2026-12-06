package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Currency;
import java.util.List;
import java.util.function.Function;

import com.vromero.portfolio.order_service.order.domain.Address;
import com.vromero.portfolio.order_service.order.domain.AddressLine;
import com.vromero.portfolio.order_service.order.domain.CancellationReason;
import com.vromero.portfolio.order_service.order.domain.City;
import com.vromero.portfolio.order_service.order.domain.CreatedAt;
import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.OrderLine;
import com.vromero.portfolio.order_service.order.domain.OrderLines;
import com.vromero.portfolio.order_service.order.domain.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.PostalCode;
import com.vromero.portfolio.order_service.order.domain.Price;
import com.vromero.portfolio.order_service.order.domain.ProductId;
import com.vromero.portfolio.order_service.order.domain.ProductName;
import com.vromero.portfolio.order_service.order.domain.Quantity;
import com.vromero.portfolio.order_service.order.domain.Region;
import com.vromero.portfolio.order_service.order.domain.RejectionReason;
import com.vromero.portfolio.order_service.order.domain.ShippingCountry;
import com.vromero.portfolio.order_service.order.domain.Total;
import com.vromero.portfolio.order_service.order.domain.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.Money;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.Version;

/**
 * Translates an {@link Order} to its {@link OrderEntity} and back (ADR-0037).
 * <p>
 * The order is rebuilt through its canonical constructor and the factory methods of its value
 * objects, so every invariant is validated again when it is loaded: stored data that is not a valid
 * order (for example, a total that is not the total of the lines) fails instead of entering the
 * domain.
 * <p>
 * The {@link Version#initial() initial} version is mapped to {@code null}, so that the entity is
 * inserted as a new one; any other version is mapped as it is.
 */
final class OrderMapper {

	private OrderMapper() {
	}

	static OrderEntity toEntity(Order order) {
		Address address = order.shippingAddress();
		return new OrderEntity(order.id().value(), order.customerId().value(), order.status().name(),
				order.lines().value().stream().map(OrderMapper::toJson).toList(), order.total().amount(),
				order.total().currency().getCurrencyCode(), address.line1().value(), valueOrNull(address.line2()),
				address.city().value(), valueOrNull(address.region()), address.postalCode().value(),
				address.country().code(), valueOrNull(order.cancellationReason()),
				valueOrNull(order.rejectionReason()), order.createdAt().value(), order.updatedAt().value(),
				order.version().isInitial() ? null : order.version().value());
	}

	/**
	 * Rebuilds the order. The clock is needed to validate that its moments are not in the future.
	 */
	static Order toDomain(OrderEntity entity, Clock clock) {
		return new Order(OrderId.of(entity.getId()), CustomerId.of(entity.getCustomerId()),
				OrderStatus.valueOf(entity.getStatus()), toLines(entity.getLines()),
				Total.of(entity.getTotalAmount(), Currency.getInstance(entity.getTotalCurrency())),
				toAddress(entity), mapOrNull(entity.getCancellationReason(), CancellationReason::of),
				mapOrNull(entity.getRejectionReason(), RejectionReason::of),
				CreatedAt.of(entity.getCreatedAt(), clock), UpdatedAt.of(entity.getUpdatedAt(), clock),
				Version.of(entity.getVersion()));
	}

	private static OrderLineJson toJson(OrderLine line) {
		return new OrderLineJson(line.productId().value(), line.productName().value(), toJson(line.unitPrice()),
				line.quantity().value());
	}

	private static MoneyJson toJson(Money money) {
		return new MoneyJson(money.amount().toPlainString(), money.currency().getCurrencyCode());
	}

	private static OrderLines toLines(List<OrderLineJson> lines) {
		return OrderLines.of(mapOrNull(lines, json -> json.stream().map(OrderMapper::toLine).toList()));
	}

	private static OrderLine toLine(OrderLineJson json) {
		return OrderLine.of(ProductId.of(json.productId()), ProductName.of(json.productName()),
				toPrice(json.unitPrice()), Quantity.of(json.quantity()));
	}

	private static Price toPrice(MoneyJson json) {
		return Price.of(new BigDecimal(json.amount()), Currency.getInstance(json.currency()));
	}

	private static Address toAddress(OrderEntity entity) {
		return Address.of(AddressLine.of(entity.getShippingLine1()),
				mapOrNull(entity.getShippingLine2(), AddressLine::of), City.of(entity.getShippingCity()),
				mapOrNull(entity.getShippingRegion(), Region::of), PostalCode.of(entity.getShippingPostalCode()),
				ShippingCountry.of(entity.getShippingCountry()));
	}

	private static <T> T valueOrNull(Value<T> value) {
		return value == null ? null : value.value();
	}

	private static <T, R> R mapOrNull(T value, Function<T, R> mapping) {
		return value == null ? null : mapping.apply(value);
	}

}
