package com.vromero.portfolio.order_service;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;

/**
 * Imports only the production classes, leaving out every test suite and the test fixtures, whose
 * compiled classes are also on the architecture test classpath.
 */
final class ProductionCode implements ImportOption {

	@Override
	public boolean includes(Location location) {
		return location.contains("/build/classes/java/main/");
	}

}
