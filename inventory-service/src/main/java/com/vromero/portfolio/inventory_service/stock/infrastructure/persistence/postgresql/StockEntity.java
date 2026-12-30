package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.Formula;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Row of the {@code stocks} table: the persistence form of a {@link com.vromero.portfolio.inventory_service.stock.domain.Stock}
 * (ADR-0037). It holds plain values without logic and never leaves the adapters; {@link StockMapper}
 * translates it to and from the aggregate.
 * <p>
 * Public because the adjustments, stored by an adapter of another package, change the units of the same row.
 * With an entity of their own, Hibernate would hold two copies of the row in a transaction, and changing one
 * would leave the other outdated.
 * <p>
 * Its id is the id of the product. The version is {@code null} for a stock that has never been stored,
 * so it is inserted, and Hibernate checks and increments it on every update (ADR-0036).
 */
@Entity
@Table(name = "stocks")
public class StockEntity {

	@Id
	@Column(name = "product_id")
	private UUID id;

	@Column(name = "product_name", nullable = false)
	private String productName;

	@Column(nullable = false)
	private Integer quantity;

	@Column(nullable = false)
	private Integer reserved;

	/** The units that are not reserved, calculated by the database. Only for searches, which filter and sort by it. */
	@Formula("quantity - reserved")
	private Integer available;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	private Long version;

	/** Required by JPA. */
	protected StockEntity() {
	}

	public StockEntity(UUID id, String productName, Integer quantity, Integer reserved, Instant createdAt,
			Instant updatedAt, Long version) {
		this.id = id;
		this.productName = productName;
		this.quantity = quantity;
		this.reserved = reserved;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.version = version;
	}

	/** Changes the units, as an adjustment leaves them. The row is updated when the transaction is flushed. */
	public void changeUnits(Integer newQuantity, Integer newReserved, Instant newUpdatedAt) {
		this.quantity = newQuantity;
		this.reserved = newReserved;
		this.updatedAt = newUpdatedAt;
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

	public Integer getReserved() {
		return reserved;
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
