package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql.StockEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Row of the {@code adjustments} table: the persistence form of an
 * {@link com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment} (ADR-0037). It holds plain
 * values without logic and never leaves the adapter.
 * <p>
 * Its changes are stored with it. The version is {@code null} for an adjustment that has never been stored, so
 * it is inserted, and Hibernate checks and increments it on every update (ADR-0036).
 */
@Entity
@Table(name = "adjustments")
class AdjustmentEntity {

	@Id
	private UUID id;

	@Column(nullable = false)
	private String status;

	@OneToMany(mappedBy = "adjustment", cascade = CascadeType.ALL)
	private List<AdjustmentChangeEntity> changes = new ArrayList<>();

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	private Long version;

	/** Required by JPA. */
	protected AdjustmentEntity() {
	}

	public AdjustmentEntity(UUID id, String status, Instant createdAt, Instant updatedAt, Long version) {
		this.id = id;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.version = version;
	}

	/** Adds the change of a stock, which is stored with the adjustment. */
	public void addChange(StockEntity stock, Integer change) {
		changes.add(new AdjustmentChangeEntity(this, stock, change));
	}

	public UUID getId() {
		return id;
	}

	public String getStatus() {
		return status;
	}

	public List<AdjustmentChangeEntity> getChanges() {
		return changes;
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
