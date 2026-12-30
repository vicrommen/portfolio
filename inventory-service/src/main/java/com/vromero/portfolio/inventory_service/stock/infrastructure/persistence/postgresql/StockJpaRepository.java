package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

/**
 * Spring Data access to {@link StockEntity}. A detail of the PostgreSQL adapters: the application
 * layer never uses it (ADR-0035).
 */
interface StockJpaRepository extends JpaRepository<StockEntity, UUID> {

	/**
	 * The stocks with those ids, with their rows locked. They are locked in the order of their ids, so
	 * that two transactions never wait for each other.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from StockEntity s where s.id in :ids order by s.id")
	List<StockEntity> findByIdsForUpdate(Collection<UUID> ids);

	/**
	 * Inserts the stock in its first version, 0 as Hibernate does, unless there is one with its id.
	 *
	 * @return the number of rows inserted: 1, or 0 if there was one
	 */
	// Native: ON CONFLICT ignores a duplicate without an error, which would abort the transaction.
	@Modifying
	@Query(value = """
			insert into stocks (product_id, product_name, quantity, reserved, created_at, updated_at, version)
			values (:#{#stock.id}, :#{#stock.productName}, :#{#stock.quantity}, :#{#stock.reserved},
			        :#{#stock.createdAt}, :#{#stock.updatedAt}, 0)
			on conflict (product_id) do nothing
			""", nativeQuery = true)
	int insertIfAbsent(StockEntity stock);

}
