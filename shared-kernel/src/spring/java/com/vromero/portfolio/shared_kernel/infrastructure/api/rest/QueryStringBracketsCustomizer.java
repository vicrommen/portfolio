package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import org.apache.catalina.connector.Connector;
import org.springframework.boot.tomcat.TomcatConnectorCustomizer;

/**
 * Lets Tomcat accept the brackets of the filters of a search ({@code status[eq]=CONFIRMED}) in the
 * query string without encoding, as {@code curl -g} and people writing URLs by hand send them
 * ({@link CriteriaQueryString}). Tomcat rejects them by default with a 400, before the request reaches
 * Spring MVC.
 */
class QueryStringBracketsCustomizer implements TomcatConnectorCustomizer {

	@Override
	public void customize(Connector connector) {
		connector.setProperty("relaxedQueryChars", "[]");
	}

}
