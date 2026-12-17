package com.vromero.portfolio.order_service.utils.mothers.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.PlainHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;

/**
 * Creates access tokens (JWT) for tests, as Keycloak issues them with the realm {@code portfolio}
 * (RFC 9068): header {@code typ: at+jwt}, and the claims {@code iss}, {@code sub}, {@code aud},
 * {@code exp}, {@code iat}, {@code auth_time}, {@code jti}, {@code client_id}, {@code scope},
 * {@code acr} and {@code roles}.
 * <p>
 * They are signed with a key generated for the test run, published by {@link #jwkSet()}, and issued
 * by {@link #ISSUER} for {@link #AUDIENCE}: the service must be configured with them. Each invalid
 * token is a valid one with one value changed.
 */
public final class AccessTokenMother {

	public static final String ISSUER = "http://keycloak.test/realms/portfolio";
	public static final String AUDIENCE = "order-service";

	private static final JOSEObjectType ACCESS_TOKEN_TYPE = new JOSEObjectType("at+jwt");
	private static final Duration LIFESPAN = Duration.ofMinutes(5);
	private static final RSAKey KEY = generateKey("test-key");
	private static final RSAKey ANOTHER_KEY = generateKey("another-key");

	private AccessTokenMother() {
	}

	/** The public keys that verify the tokens (JWKS), to be served to the service. */
	public static String jwkSet() {
		return new JWKSet(KEY.toPublicJWK()).toString();
	}

	/** A valid token of a new user (random subject) with the role {@code USER}. */
	public static String random() {
		return ofUser(UUID.randomUUID());
	}

	/** A valid token of the given user with the role {@code USER}. */
	public static String ofUser(UUID subject) {
		return sign(header(), claims(subject, "USER").build(), KEY);
	}

	/** A valid token of a new administrator (random subject) with the role {@code ADMIN}. */
	public static String ofAdministrator() {
		return sign(header(), claims(UUID.randomUUID(), "ADMIN").build(), KEY);
	}

	/** A token of a new user that expired a minute ago. */
	public static String expired() {
		Instant issuedAt = Instant.now().minus(LIFESPAN).minusSeconds(60);
		return sign(header(), claims(UUID.randomUUID(), "USER")
				.issueTime(Date.from(issuedAt))
				.claim("auth_time", issuedAt.getEpochSecond())
				.expirationTime(Date.from(issuedAt.plus(LIFESPAN)))
				.build(), KEY);
	}

	/** A token of a new user issued for another audience. */
	public static String withAudience(String audience) {
		return sign(header(), claims(UUID.randomUUID(), "USER").audience(audience).build(), KEY);
	}

	/** A token of a new user issued by another issuer. */
	public static String withIssuer(String issuer) {
		return sign(header(), claims(UUID.randomUUID(), "USER").issuer(issuer).build(), KEY);
	}

	/** A token of a new user whose header declares another type, such as {@code JWT} for an ID token. */
	public static String withType(String type) {
		return sign(header(new JOSEObjectType(type)), claims(UUID.randomUUID(), "USER").build(), KEY);
	}

	/** A token of a new user signed with a key that the service does not know. */
	public static String signedWithAnotherKey() {
		return sign(header(), claims(UUID.randomUUID(), "USER").build(), ANOTHER_KEY);
	}

	/** A token of a new user without a signature: its header declares the algorithm {@code none}. */
	public static String withoutSignature() {
		PlainHeader header = new PlainHeader.Builder().type(ACCESS_TOKEN_TYPE).build();
		return new PlainJWT(header, claims(UUID.randomUUID(), "USER").build()).serialize();
	}

	/**
	 * A token of a new user signed with a symmetric algorithm ({@code HS256}) whose secret is the public
	 * key of the service, which anyone can download: the attack of the confusion of algorithms.
	 */
	public static String signedWithHmacUsingThePublicKey() {
		JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.HS256).type(ACCESS_TOKEN_TYPE)
				.keyID(KEY.getKeyID()).build();
		try {
			SignedJWT jwt = new SignedJWT(header, claims(UUID.randomUUID(), "USER").build());
			jwt.sign(new MACSigner(KEY.toRSAPublicKey().getEncoded()));
			return jwt.serialize();
		} catch (JOSEException e) {
			throw new IllegalStateException("The test access token could not be signed", e);
		}
	}

	/** A value that is not a JWT. */
	public static String malformedValue() {
		return "not-a-jwt";
	}

	private static JWSHeader header() {
		return header(ACCESS_TOKEN_TYPE);
	}

	private static JWSHeader header(JOSEObjectType type) {
		return new JWSHeader.Builder(JWSAlgorithm.RS256).type(type).keyID(KEY.getKeyID()).build();
	}

	private static JWTClaimsSet.Builder claims(UUID subject, String role) {
		Instant now = Instant.now();
		return new JWTClaimsSet.Builder()
				.issuer(ISSUER)
				.subject(subject.toString())
				.audience(AUDIENCE)
				.issueTime(Date.from(now))
				.expirationTime(Date.from(now.plus(LIFESPAN)))
				.jwtID(UUID.randomUUID().toString())
				.claim("auth_time", now.getEpochSecond())
				.claim("client_id", "portfolio-cli")
				.claim("scope", "openid")
				.claim("acr", "1")
				.claim("roles", List.of(role));
	}

	private static String sign(JWSHeader header, JWTClaimsSet claims, RSAKey key) {
		try {
			SignedJWT jwt = new SignedJWT(header, claims);
			jwt.sign(new RSASSASigner(key));
			return jwt.serialize();
		} catch (JOSEException e) {
			throw new IllegalStateException("The test access token could not be signed", e);
		}
	}

	private static RSAKey generateKey(String keyId) {
		try {
			return new RSAKeyGenerator(2048).keyID(keyId).generate();
		} catch (JOSEException e) {
			throw new IllegalStateException("The test signing key could not be generated", e);
		}
	}

}
