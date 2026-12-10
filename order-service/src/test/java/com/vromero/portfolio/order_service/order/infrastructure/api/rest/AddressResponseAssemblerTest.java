package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.AddressResponseAssertions.assertHasNoOptionalParts;
import static com.vromero.portfolio.order_service.utils.assertions.order.api.rest.AddressResponseAssertions.assertRepresents;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;

class AddressResponseAssemblerTest {

	@Test
	void representsEveryPartOfTheAddress() {
		// Given an address with every part
		Address address = AddressMother.inSpain();

		// When its response is built
		AddressResponse response = AddressResponseAssembler.toResponse(address);

		// Then it represents the address
		assertRepresents(address, response);
	}

	@Test
	void hasNoOptionalPartsOfAnAddressWithoutThem() {
		// Given an address without second line nor region
		Address address = AddressMother.inSpainWithoutOptionalParts();

		// When its response is built
		AddressResponse response = AddressResponseAssembler.toResponse(address);

		// Then they are missing in the response
		assertHasNoOptionalParts(response);
	}

}
