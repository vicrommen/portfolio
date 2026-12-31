package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.reservestock.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.adjustment.application.reserve.ReserveStockCommand;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.reservestock.v1.ReserveStockPayload.ProductUnits;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.UnprocessableCommandException;

class ReserveStockPayloadTest {

	private static final UUID ADJUSTMENT = AdjustmentIdMother.random().value();
	private static final UUID SHOES = ProductIdMother.validValue();
	private static final UUID BACKPACK = ProductIdMother.validValue();

	@Test
	void convertsTheUnitsOfEveryProduct() {
		// Given a payload with the units of two products
		ReserveStockPayload payload = new ReserveStockPayload(ADJUSTMENT,
				List.of(new ProductUnits(SHOES, 2), new ProductUnits(BACKPACK, 1)));

		// When it is converted into the command
		ReserveStockCommand command = payload.toCommand();

		// Then it has the same adjustment and the units of each product
		assertThat(command).isEqualTo(new ReserveStockCommand(ADJUSTMENT, Map.of(SHOES, 2, BACKPACK, 1)));
	}

	@Test
	void keepsMissingPartsAsNull() {
		// Given a payload without any part
		ReserveStockPayload payload = new ReserveStockPayload(null, null);

		// When it is converted into the command
		// Then its parts are missing too, for the domain to reject them
		assertThat(payload.toCommand()).isEqualTo(new ReserveStockCommand(null, null));
	}

	@Test
	void rejectsARepeatedProduct() {
		// Given a payload with the same product twice
		ReserveStockPayload payload = new ReserveStockPayload(ADJUSTMENT,
				List.of(new ProductUnits(SHOES, 2), new ProductUnits(SHOES, 1)));

		// When it is converted into the command
		// Then it is rejected, naming the product
		assertThatThrownBy(payload::toCommand).isInstanceOf(UnprocessableCommandException.class)
				.hasMessage("products must not repeat a product, but repeated " + SHOES);
	}

}
