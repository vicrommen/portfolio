package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Row of the {@code stock_movements} table: the persistence form of a
 * {@link com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement} (ADR-0037). It
 * holds plain values without logic and never leaves the adapter; {@link StockMovementMapper} translates
 * it to and from the movement.
 * <p>
 * The version is {@code null} for a movement that has never been stored, so it is inserted, and Hibernate checks
 * and increments it on every update (ADR-0036). Without it, Spring Data would take every movement as a stored
 * one, since its id is always set, and a new one would overwrite the stored one with the same id.
 */
@Entity
@Table(name = "stock_movements")
class StockMovementEntity {

	@EmbeddedId
	private StockMovementEntityId id;

	@Column(name = "quantity_change", nullable = false)
	private Integer change;

	@Column(nullable = false)
	private String status;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	private Long version;

	/** Required by JPA. */
	protected StockMovementEntity() {
	}

	public StockMovementEntity(StockMovementEntityId id, Integer change, String status, Instant createdAt,
			Instant updatedAt, Long version) {
		this.id = id;
		this.change = change;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.version = version;
	}

	public StockMovementEntityId getId() {
		return id;
	}

	public Integer getChange() {
		return change;
	}

	public String getStatus() {
		return status;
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
