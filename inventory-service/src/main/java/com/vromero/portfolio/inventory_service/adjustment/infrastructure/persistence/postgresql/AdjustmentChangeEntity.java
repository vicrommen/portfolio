package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql.StockEntity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/**
 * Row of the {@code adjustment_changes} table, which joins an adjustment and each stock that it changes, with
 * the units of the change. It is identified by both, and stored with its adjustment. It is never updated, so it
 * has no version.
 */
@Entity
@Table(name = "adjustment_changes")
class AdjustmentChangeEntity {

	@EmbeddedId
	private AdjustmentChangeEntityId id;

	@MapsId("adjustmentId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "adjustment_id")
	private AdjustmentEntity adjustment;

	@MapsId("productId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "product_id")
	private StockEntity stock;

	@Column(name = "quantity_change", nullable = false)
	private Integer change;

	/** Required by JPA. */
	protected AdjustmentChangeEntity() {
	}

	public AdjustmentChangeEntity(AdjustmentEntity adjustment, StockEntity stock, Integer change) {
		this.id = new AdjustmentChangeEntityId(adjustment.getId(), stock.getId());
		this.adjustment = adjustment;
		this.stock = stock;
		this.change = change;
	}

	public AdjustmentChangeEntityId getId() {
		return id;
	}

	public StockEntity getStock() {
		return stock;
	}

	public Integer getChange() {
		return change;
	}

}
