package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Row of the {@code orders} table: the persistence form of an {@link com.vromero.portfolio.order_service.order.domain.Order}
 * (ADR-0037). It holds plain values without logic and never leaves the adapter; {@link OrderMapper}
 * translates it to and from the aggregate.
 * <p>
 * The lines are stored as a JSON array ({@link OrderLineJson}). The version is {@code null} for an
 * order that has never been stored, so it is inserted, and Hibernate checks and increments it on
 * every update (ADR-0036).
 */
@Entity
@Table(name = "orders")
public class OrderEntity {

	@Id
	private UUID id;

	@Column(name = "customer_id", nullable = false)
	private UUID customerId;

	@Column(nullable = false)
	private String status;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private List<OrderLineJson> lines;

	@Column(name = "total_amount", nullable = false)
	private BigDecimal totalAmount;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(name = "total_currency", nullable = false, length = 3)
	private String totalCurrency;

	@Column(name = "shipping_line1", nullable = false)
	private String shippingLine1;

	@Column(name = "shipping_line2")
	private String shippingLine2;

	@Column(name = "shipping_city", nullable = false)
	private String shippingCity;

	@Column(name = "shipping_region")
	private String shippingRegion;

	@Column(name = "shipping_postal_code", nullable = false)
	private String shippingPostalCode;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(name = "shipping_country", nullable = false, length = 2)
	private String shippingCountry;

	@Column(name = "cancellation_reason")
	private String cancellationReason;

	@Column(name = "rejection_reason")
	private String rejectionReason;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	private Long version;

	/** Required by JPA. */
	protected OrderEntity() {
	}

	public OrderEntity(UUID id, UUID customerId, String status, List<OrderLineJson> lines, BigDecimal totalAmount,
			String totalCurrency, String shippingLine1, String shippingLine2, String shippingCity,
			String shippingRegion, String shippingPostalCode, String shippingCountry, String cancellationReason,
			String rejectionReason, Instant createdAt, Instant updatedAt, Long version) {
		this.id = id;
		this.customerId = customerId;
		this.status = status;
		this.lines = lines;
		this.totalAmount = totalAmount;
		this.totalCurrency = totalCurrency;
		this.shippingLine1 = shippingLine1;
		this.shippingLine2 = shippingLine2;
		this.shippingCity = shippingCity;
		this.shippingRegion = shippingRegion;
		this.shippingPostalCode = shippingPostalCode;
		this.shippingCountry = shippingCountry;
		this.cancellationReason = cancellationReason;
		this.rejectionReason = rejectionReason;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.version = version;
	}

	public UUID getId() {
		return id;
	}

	public UUID getCustomerId() {
		return customerId;
	}

	public String getStatus() {
		return status;
	}

	public List<OrderLineJson> getLines() {
		return lines;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public String getTotalCurrency() {
		return totalCurrency;
	}

	public String getShippingLine1() {
		return shippingLine1;
	}

	public String getShippingLine2() {
		return shippingLine2;
	}

	public String getShippingCity() {
		return shippingCity;
	}

	public String getShippingRegion() {
		return shippingRegion;
	}

	public String getShippingPostalCode() {
		return shippingPostalCode;
	}

	public String getShippingCountry() {
		return shippingCountry;
	}

	public String getCancellationReason() {
		return cancellationReason;
	}

	public String getRejectionReason() {
		return rejectionReason;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public Long getVersion() {
		return version;
	}

}
