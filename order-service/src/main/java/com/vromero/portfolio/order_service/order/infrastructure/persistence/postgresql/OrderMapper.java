package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine1;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine2;
import com.vromero.portfolio.order_service.order.domain.address.City;
import com.vromero.portfolio.order_service.order.domain.address.PostalCode;
import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.order_service.order.domain.address.ShippingCountry;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.Price;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.ProductName;
import com.vromero.portfolio.order_service.order.domain.line.Quantity;
import com.vromero.portfolio.order_service.order.domain.line.Total;
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.status.RejectionReason;
import com.vromero.portfolio.order_service.order.domain.timestamp.CreatedAt;
import com.vromero.portfolio.order_service.order.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.domain.money.Money;

/**
 * Translates an {@link Order} to its {@link OrderEntity} and back (ADR-0037).
 * <p>
 * The order is rebuilt through its canonical constructor and the factory methods of its value
 * objects, so every invariant is validated again when it is loaded: stored data that is not a valid
 * order (for example, a total that is not the total of the lines) fails instead of entering the
 * domain.
 * <p>
 * The version is mapped as it is: an order that has never been stored has none, and neither has its
 * entity, so it is inserted as a new one.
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
				valueOrNull(order.version()));
	}

	static Order toDomain(OrderEntity entity) {
		return new Order(OrderId.of(entity.getId()), CustomerId.of(entity.getCustomerId()),
				OrderStatus.valueOf(entity.getStatus()), toLines(entity.getLines()),
				Total.of(entity.getTotalAmount(), Currency.getInstance(entity.getTotalCurrency())),
				toAddress(entity), CancellationReason.of(entity.getCancellationReason()),
				RejectionReason.of(entity.getRejectionReason()),
				CreatedAt.restore(entity.getCreatedAt()), UpdatedAt.restore(entity.getUpdatedAt()),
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
		return OrderLines.of(ValueUtils.ofNullable(lines, json -> json.stream().map(OrderMapper::toLine).toList()));
	}

	private static OrderLine toLine(OrderLineJson json) {
		return OrderLine.of(ProductId.of(json.productId()), ProductName.of(json.productName()),
				toPrice(json.unitPrice()), Quantity.of(json.quantity()));
	}

	private static Price toPrice(MoneyJson json) {
		return Price.of(new BigDecimal(json.amount()), Currency.getInstance(json.currency()));
	}

	private static Address toAddress(OrderEntity entity) {
		return Address.of(AddressLine1.of(entity.getShippingLine1()),
				AddressLine2.of(entity.getShippingLine2()), City.of(entity.getShippingCity()),
				Region.of(entity.getShippingRegion()), PostalCode.of(entity.getShippingPostalCode()),
				ShippingCountry.of(entity.getShippingCountry()));
	}

	private static <T> T valueOrNull(Value<T> value) {
		return value == null ? null : value.value();
	}

}
