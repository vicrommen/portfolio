package com.vromero.portfolio.shared_kernel.utils.security;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import com.github.dockerjava.api.command.InspectContainerResponse;

/**
 * Keycloak with the realm {@code portfolio} of the Compose environment
 * ({@code keycloak/portfolio-realm.json}), the same file and not a copy, and the tokens it issues.
 * <p>
 * Every password of the realm and the secret of {@code portfolio-service} are {@value #PASSWORD}.
 * User tokens need a browser in the flows of the realm, so once started the client
 * {@code portfolio-cli} also accepts the password grant, only in this container: its tokens are the
 * same as those of the device flow.
 * <p>
 * The realm file is read from the folder of a microservice, where Gradle runs its tests and
 * {@code bootTestRun}.
 */
public final class PortfolioRealmContainer extends GenericContainer<PortfolioRealmContainer> {

	private static final Path REALM_FILE = Path.of("../keycloak/portfolio-realm.json");
	private static final String REALM = "portfolio";
	public static final String PASSWORD = "integration-test";
	private static final int HTTP_PORT = 8080;
	private static final int MANAGEMENT_PORT = 9000;

	/** @param image the image of Keycloak, which each microservice declares in its {@code ContainerImages} (ADR-0013) */
	public PortfolioRealmContainer(String image) {
		super(DockerImageName.parse(image));
		withCommand("start-dev", "--import-realm");
		withCopyFileToContainer(MountableFile.forHostPath(REALM_FILE), "/opt/keycloak/data/import/portfolio-realm.json");
		withEnv("KC_BOOTSTRAP_ADMIN_USERNAME", "admin");
		withEnv("KC_BOOTSTRAP_ADMIN_PASSWORD", PASSWORD);
		withEnv("KC_HEALTH_ENABLED", "true");
		withEnv("KEYCLOAK_REALM_ADMIN_PASSWORD", PASSWORD);
		withEnv("KEYCLOAK_REALM_ALICE_PASSWORD", PASSWORD);
		withEnv("KEYCLOAK_REALM_BOB_PASSWORD", PASSWORD);
		withEnv("KEYCLOAK_PORTFOLIO_SERVICE_CLIENT_SECRET", PASSWORD);
		withExposedPorts(HTTP_PORT, MANAGEMENT_PORT);
		waitingFor(Wait.forHttp("/health/ready").forPort(MANAGEMENT_PORT));
		withStartupTimeout(Duration.ofMinutes(2));
	}

	/** Issuer ({@code iss}) of the tokens: the realm at the URL they are requested from. */
	public String issuerUri() {
		return baseUrl() + "/realms/" + REALM;
	}

	/** Public keys of the realm (JWKS). */
	public String jwkSetUri() {
		return issuerUri() + "/protocol/openid-connect/certs";
	}

	/** Access token of a user, issued to the client {@code portfolio-cli}. */
	public String accessTokenOf(RealmUser user) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "password");
		form.add("client_id", "portfolio-cli");
		form.add("scope", "openid");
		form.add("username", user.username());
		form.add("password", PASSWORD);
		return requestToken(REALM, form, null);
	}

	/** Access token of the service account of the client {@code portfolio-service} (client credentials). */
	public String accessTokenOfPortfolioService() {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "client_credentials");
		return requestToken(REALM, form, "portfolio-service");
	}

	@Override
	protected void containerIsStarted(InspectContainerResponse containerInfo) {
		enablePasswordGrantOfPortfolioCli();
	}

	private void enablePasswordGrantOfPortfolioCli() {
		String adminToken = adminToken();
		RestClient admin = RestClient.builder()
				.baseUrl(baseUrl() + "/admin/realms/" + REALM)
				.defaultHeader("Authorization", "Bearer " + adminToken)
				.build();
		List<Map<String, Object>> clients = admin.get()
				.uri("/clients?clientId={clientId}", "portfolio-cli")
				.retrieve()
				.body(new ParameterizedTypeReference<>() {
				});
		Map<String, Object> client = clients.getFirst();
		client.put("directAccessGrantsEnabled", true);
		admin.put()
				.uri("/clients/{id}", client.get("id"))
				.contentType(MediaType.APPLICATION_JSON)
				.body(client)
				.retrieve()
				.toBodilessEntity();
	}

	private String adminToken() {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "password");
		form.add("client_id", "admin-cli");
		form.add("username", "admin");
		form.add("password", PASSWORD);
		return requestToken("master", form, null);
	}

	private String requestToken(String realm, MultiValueMap<String, String> form, String confidentialClientId) {
		RestClient.RequestBodySpec request = RestClient.create()
				.post()
				.uri(baseUrl() + "/realms/{realm}/protocol/openid-connect/token", realm)
				.contentType(MediaType.APPLICATION_FORM_URLENCODED);
		if (confidentialClientId != null) {
			request.headers(headers -> headers.setBasicAuth(confidentialClientId, PASSWORD));
		}
		Map<?, ?> response = request.body(form).retrieve().body(Map.class);
		return (String) response.get("access_token");
	}

	private String baseUrl() {
		return "http://" + getHost() + ":" + getMappedPort(HTTP_PORT);
	}

}
