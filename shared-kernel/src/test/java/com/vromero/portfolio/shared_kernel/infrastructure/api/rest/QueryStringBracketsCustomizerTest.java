package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.catalina.connector.Connector;
import org.junit.jupiter.api.Test;

class QueryStringBracketsCustomizerTest {

	@Test
	void letsTheConnectorAcceptBracketsInTheQueryString() {
		// Given a Tomcat connector
		Connector connector = new Connector();

		// When it is customized
		new QueryStringBracketsCustomizer().customize(connector);

		// Then it accepts the brackets of the filters without encoding
		assertThat(connector.getProperty("relaxedQueryChars")).isEqualTo("[]");
	}

}
