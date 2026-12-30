package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.time.Instant;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Row of the {@code stock_movements} table: the persistence form of a
 * {@link com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement} (ADR-0037). It
 * holds plain values without logic and never leaves the adapter; {@link StockMovementMapper} translates
 * it to and from the movement.
 * <p>
 * Rows are only inserted, never updated, so the entity has no version, and it is always new
 * ({@link Persistable}): Spring Data inserts it directly ({@code persist}) instead of looking it up by
 * its id first ({@code merge}), which would overwrite a stored movement with the same id.
 */
@Entity
@Table(name = "stock_movements")
class StockMovementEntity implements Persistable<StockMovementEntityId> {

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

	/** Required by JPA. */
	protected StockMovementEntity() {
	}

	public StockMovementEntity(StockMovementEntityId id, Integer change, String status, Instant createdAt,
			Instant updatedAt) {
		this.id = id;
		this.change = change;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	@Override
	public StockMovementEntityId getId() {
		return id;
	}

	/** Always {@code true}: a movement is only inserted, never updated. */
	@Override
	public boolean isNew() {
		return true;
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

}
