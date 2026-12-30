package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.vromero.portfolio.inventory_service.AbstractIntegrationTest;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentQueryRepository;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentRepository;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.inventory_service.stock.domain.StockRepository;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class PostgreSqlAdjustmentQueryRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private AdjustmentQueryRepository adjustmentQueryRepository;

	@Autowired
	private AdjustmentRepository adjustmentRepository;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private TransactionTemplate transaction;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Test
	void findsAnAdjustmentWithoutLockingIt() {
		// Given a stored reservation
		Stock stock = storeStock();
		Adjustment adjustment = storeReservation(stock, 2);

		transaction.executeWithoutResult(status -> {
			// When it is found without locking it, in a transaction that has not ended
			Adjustment found = adjustmentQueryRepository.findById(adjustment.id()).orElseThrow();

			// Then it is found as it was stored, and another transaction can lock it and its stock
			assertStoredAs(adjustment, 0, found);
			assertThat(canBeLocked("adjustments", "id", adjustment.id().value())).isTrue();
			assertThat(canBeLocked("stocks", "product_id", stock.id().value())).isTrue();
		});
	}

	@Test
	void findsNothingWithoutLockingWhenTheAdjustmentIsNotStored() {
		// When an adjustment that is not stored is searched
		// Then nothing is found
		assertThat(adjustmentQueryRepository.findById(AdjustmentIdMother.random())).isEmpty();
	}

	@Test
	void findsAnAdjustmentWithItsStocksAsTheyAreNow() {
		// Given a stored reservation of 2 units of a stock, which later has 1 more reserved by another one
		Stock stock = storeStock();
		Adjustment first = storeReservation(stock, 2);
		Adjustment second = storeReservation(storedStock(stock), 1);

		// When the first one is found
		Adjustment found = transaction
				.execute(status -> adjustmentQueryRepository.findByIdForUpdate(first.id()).orElseThrow());

		// Then it is found as it was stored, but its stock is as the second one left it
		assertStoredAs(AdjustmentMother.withStocks(first, second.stocks()), 0, found);
	}

	@Test
	void findsNothingWhenTheAdjustmentIsNotStored() {
		// When an adjustment that is not stored is searched
		// Then nothing is found
		transaction.executeWithoutResult(status -> assertThat(
				adjustmentQueryRepository.findByIdForUpdate(AdjustmentIdMother.random())).isEmpty());
	}

	@Test
	void locksTheAdjustmentAndItsStocks() {
		// Given a stored reservation, and a stock that it does not change
		Stock stock = storeStock();
		Stock free = storeStock();
		Adjustment adjustment = storeReservation(stock, 2);

		transaction.executeWithoutResult(status -> {
			// When it is found, in a transaction that has not ended
			adjustmentQueryRepository.findByIdForUpdate(adjustment.id());

			// Then another transaction can lock neither it nor its stock, but it can lock the other one
			assertThat(canBeLocked("adjustments", "id", adjustment.id().value())).isFalse();
			assertThat(canBeLocked("stocks", "product_id", stock.id().value())).isFalse();
			assertThat(canBeLocked("stocks", "product_id", free.id().value())).isTrue();
		});

		// And it can lock both once the transaction ends
		assertThat(canBeLocked("adjustments", "id", adjustment.id().value())).isTrue();
		assertThat(canBeLocked("stocks", "product_id", stock.id().value())).isTrue();
	}

	@Test
	void rejectsFindingWithoutATransaction() {
		// When an adjustment is searched without a transaction
		// Then it is rejected, since it would not stay locked
		assertThatThrownBy(() -> adjustmentQueryRepository.findByIdForUpdate(AdjustmentIdMother.random()))
				.isInstanceOf(IllegalTransactionStateException.class);
	}

	/** Whether a transaction apart from the current one can lock the row, without waiting for it. */
	private boolean canBeLocked(String table, String idColumn, UUID id) {
		TransactionTemplate another = new TransactionTemplate(transactionManager);
		another.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		return another.execute(status -> !jdbcTemplate.queryForList(
				"SELECT 1 FROM " + table + " WHERE " + idColumn + " = ? FOR UPDATE SKIP LOCKED", id).isEmpty());
	}

	private Stock storeStock() {
		return stockRepository.save(StockMother.withVersion(StockMother.withUnits(StockMother.random(), 10, 0), null));
	}

	private Stock storedStock(Stock stock) {
		return stockQueryRepository.findById(stock.id()).orElseThrow();
	}

	/** Stores a reservation of some units of the stock, locked as a use case does. */
	private Adjustment storeReservation(Stock stock, int units) {
		return transaction.execute(status -> {
			List<Stock> locked = stockQueryRepository.findByIdsForUpdate(Set.of(stock.id()));
			return adjustmentRepository.save(Adjustment.reserve(AdjustmentIdMother.random(),
					AdjustmentMother.changesOf(stock, QuantityChangeMother.exitOf(units)), locked,
					InstantMother.fixedClock()).value());
		});
	}

}
