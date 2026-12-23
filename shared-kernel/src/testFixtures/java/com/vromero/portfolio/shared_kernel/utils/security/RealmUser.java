package com.vromero.portfolio.shared_kernel.utils.security;

import java.util.UUID;

/**
 * Users of the realm {@code portfolio} ({@code keycloak/portfolio-realm.json}), with the fixed ids
 * that the realm gives them: the subject ({@code sub}) of their tokens.
 */
public enum RealmUser {

	ADMIN("admin", "5768a6fa-f550-499e-9a11-3f191cd5cb0d"),
	ALICE("alice", "3703d0a2-89ca-4411-8434-65f9455be6e3"),
	BOB("bob", "24495bf1-c479-48a5-8e8b-3bbd69c39749");

	/** Id of the service account of the client {@code portfolio-service} (client credentials). */
	public static final UUID PORTFOLIO_SERVICE_ACCOUNT_ID = UUID.fromString("94d3a3dd-5470-44d3-85c3-16695b7218b9");

	private final String username;
	private final UUID id;

	RealmUser(String username, String id) {
		this.username = username;
		this.id = UUID.fromString(id);
	}

	public String username() {
		return username;
	}

	public UUID id() {
		return id;
	}

}
