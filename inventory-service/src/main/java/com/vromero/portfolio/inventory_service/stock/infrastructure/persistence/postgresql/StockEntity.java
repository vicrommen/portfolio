package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Row of the {@code stocks} table: the persistence form of a {@link com.vromero.portfolio.inventory_service.stock.domain.Stock}
 * (ADR-0037). It holds plain values without logic and never leaves the adapter; {@link StockMapper}
 * translates it to and from the aggregate.
 * <p>
 * Its id is the id of the product. The version is {@code null} for a stock that has never been stored,
 * so it is inserted, and Hibernate checks and increments it on every update (ADR-0036).
 */
@Entity
@Table(name = "stocks")
class StockEntity {

	@Id
	@Column(name = "product_id")
	private UUID id;

	@Column(name = "product_name", nullable = false)
	private String productName;

	@Column(nullable = false)
	private Integer quantity;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	private Long version;

	/** Required by JPA. */
	protected StockEntity() {
	}

	public StockEntity(UUID id, String productName, Integer quantity, Instant createdAt, Instant updatedAt,
			Long version) {
		this.id = id;
		this.productName = productName;
		this.quantity = quantity;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.version = version;
	}

	public UUID getId() {
		return id;
	}

	public String getProductName() {
		return productName;
	}

	public Integer getQuantity() {
		return quantity;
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
