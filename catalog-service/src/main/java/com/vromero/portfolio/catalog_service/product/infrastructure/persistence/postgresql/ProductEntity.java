package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Row of the {@code products} table: the persistence form of a {@link com.vromero.portfolio.catalog_service.product.domain.Product}
 * (ADR-0037). It holds plain values without logic and never leaves the adapter; {@link ProductMapper}
 * translates it to and from the aggregate.
 * <p>
 * The version is {@code null} for a product that has never been stored, so it is inserted, and
 * Hibernate checks and increments it on every update (ADR-0036).
 */
@Entity
@Table(name = "products")
class ProductEntity {

	@Id
	private UUID id;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private String description;

	@Column(name = "price_amount", nullable = false)
	private BigDecimal priceAmount;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(name = "price_currency", nullable = false, length = 3)
	private String priceCurrency;

	@Column(nullable = false)
	private String status;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	private Long version;

	/** Required by JPA. */
	protected ProductEntity() {
	}

	public ProductEntity(UUID id, String name, String description, BigDecimal priceAmount, String priceCurrency,
			String status, Instant createdAt, Instant updatedAt, Long version) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.priceAmount = priceAmount;
		this.priceCurrency = priceCurrency;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
		this.version = version;
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public BigDecimal getPriceAmount() {
		return priceAmount;
	}

	public String getPriceCurrency() {
		return priceCurrency;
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
