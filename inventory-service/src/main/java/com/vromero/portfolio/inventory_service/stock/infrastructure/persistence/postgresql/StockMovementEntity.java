package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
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
class StockMovementEntity implements Persistable<UUID> {

	@Id
	private UUID id;

	@Column(name = "product_id", nullable = false)
	private UUID productId;

	@Column(name = "quantity_change", nullable = false)
	private Integer change;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	/** Required by JPA. */
	protected StockMovementEntity() {
	}

	public StockMovementEntity(UUID id, UUID productId, Integer change, Instant createdAt) {
		this.id = id;
		this.productId = productId;
		this.change = change;
		this.createdAt = createdAt;
	}

	@Override
	public UUID getId() {
		return id;
	}

	/** Always {@code true}: a movement is only inserted, never updated. */
	@Override
	public boolean isNew() {
		return true;
	}

	public UUID getProductId() {
		return productId;
	}

	public Integer getChange() {
		return change;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
