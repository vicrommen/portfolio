package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.IllegalTransactionStateException;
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

class PostgreSqlAdjustmentRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private AdjustmentRepository adjustmentRepository;

	@Autowired
	private AdjustmentQueryRepository adjustmentQueryRepository;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private StockQueryRepository stockQueryRepository;

	@Autowired
	private TransactionTemplate transaction;

	@Test
	void savesANewAdjustmentAndTheUnitsOfItsStocks() {
		// Given two stored stocks
		Stock first = storeStock(10, 3);
		Stock second = storeStock(5, 0);

		// When units of both are reserved, and the adjustment is saved
		Adjustment reservation = reservation(first, 4, second, 2);
		Adjustment saved = save(reservation, first, second);

		// Then it is returned with its first version, and stored as it was
		assertStoredAs(reservation, 0, saved);
		assertStoredAs(reservation, 0, stored(saved));

		// And the stocks have the units of the adjustment, in a new version, and keep the rest
		assertStock(first, 10, 7, reservation);
		assertStock(second, 5, 2, reservation);
	}

	@Test
	void savesAChangeOfAnAdjustmentAndTheUnitsOfItsStocks() {
		// Given a stored reservation of 4 units of a stock and 2 of another one
		Stock first = storeStock(10, 3);
		Stock second = storeStock(5, 0);
		Adjustment reservation = save(reservation(first, 4, second, 2), first, second);

		// When it is loaded, confirmed and saved in a transaction
		Adjustment confirmed = transaction.execute(status -> adjustmentRepository.save(adjustmentQueryRepository
				.findByIdForUpdate(reservation.id()).orElseThrow().confirm(InstantMother.fixedClock()).value()));

		// Then it is stored confirmed, with the next version
		assertStoredAs(reservation.confirm(InstantMother.fixedClock()).value(), 1, confirmed);
		assertStoredAs(confirmed, 1, stored(reservation));

		// And its units have left the stocks
		assertUnits(6, 3, 2, storedStock(first));
		assertUnits(3, 0, 2, storedStock(second));
	}

	@Test
	void rejectsANewAdjustmentWithAnIdAlreadyStored() {
		// Given a stored adjustment
		Stock stock = storeStock(10, 0);
		Stock other = storeStock(10, 0);
		Adjustment reservation = reservation(stock, 1, other, 1);
		save(reservation, stock, other);

		// When a new one with the same id is saved
		// Then it is rejected by the primary key, and the units of the stocks are not changed again
		assertThatThrownBy(() -> save(reservation, stock, other)).isInstanceOf(DataIntegrityViolationException.class);
		assertUnits(10, 1, 1, storedStock(stock));
	}

	@Test
	void rejectsSavingWithoutATransaction() {
		// Given an adjustment of two stored stocks
		Stock first = storeStock(10, 0);
		Stock second = storeStock(10, 0);
		Adjustment reservation = reservation(first, 1, second, 1);

		// When it is saved without a transaction
		// Then it is rejected, since its stocks are not locked
		assertThatThrownBy(() -> adjustmentRepository.save(reservation))
				.isInstanceOf(IllegalTransactionStateException.class);
	}

	/** Saves the adjustment with its stocks locked, as a use case does. */
	private Adjustment save(Adjustment adjustment, Stock first, Stock second) {
		return transaction.execute(status -> {
			stockQueryRepository.findByIdsForUpdate(Set.of(first.id(), second.id()));
			return adjustmentRepository.save(adjustment);
		});
	}

	private Stock storeStock(int quantity, int reserved) {
		return stockRepository
				.save(StockMother.withVersion(StockMother.withUnits(StockMother.random(), quantity, reserved), null));
	}

	private static Adjustment reservation(Stock first, int firstUnits, Stock second, int secondUnits) {
		return Adjustment.reserve(AdjustmentIdMother.random(),
				AdjustmentMother.changesOf(first, QuantityChangeMother.exitOf(firstUnits), second,
						QuantityChangeMother.exitOf(secondUnits)),
				List.of(first, second), InstantMother.fixedClock()).value();
	}

	private Adjustment stored(Adjustment adjustment) {
		return transaction
				.execute(status -> adjustmentQueryRepository.findByIdForUpdate(adjustment.id()).orElseThrow());
	}

	private Stock storedStock(Stock stock) {
		return stockQueryRepository.findById(stock.id()).orElseThrow();
	}

	private void assertStock(Stock original, int quantity, int reserved, Adjustment adjustment) {
		Stock actual = storedStock(original);
		assertUnits(quantity, reserved, 1, actual);
		assertThat(actual.updatedAt().value()).isEqualTo(adjustment.updatedAt().value());
		assertThat(actual.productName()).isEqualTo(original.productName());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	private static void assertUnits(int quantity, int reserved, long version, Stock actual) {
		assertThat(actual.quantity().value()).isEqualTo(quantity);
		assertThat(actual.reserved().value()).isEqualTo(reserved);
		assertThat(actual.version().value()).isEqualTo(version);
	}

}
