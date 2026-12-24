package com.meetflow.auth;

import java.time.Instant;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Needs a PostgreSQL reachable with the DB_* variables; every test rolls back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthApiTests {

	private static final String PASSWORD = "correct-horse";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Value("${meetflow.frontend-url}")
	private String frontendUrl;

	@Test
	void registerOpensASessionAndHashesThePassword() throws Exception {
		String body = register("Ana García", "Ana@Test.example", PASSWORD)
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.user.name").value("Ana García"))
			.andExpect(jsonPath("$.user.email").value("ana@test.example"))
			.andExpect(jsonPath("$.user.passwordHash").doesNotExist())
			.andReturn().getResponse().getContentAsString();

		me(JsonPath.read(body, "$.accessToken"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("ana@test.example"));
		entityManager.flush();
		assertThat(jdbc.queryForObject("select password_hash from users where email = 'ana@test.example'",
				String.class))
			.startsWith("$2");
	}

	@Test
	void registerRejectsAnEmailAlreadyInUseIgnoringCase() throws Exception {
		register("Ana", "ana@test.example", PASSWORD).andExpect(status().isCreated());

		register("Other", "ANA@test.example", PASSWORD)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));
	}

	@Test
	void registerReportsEveryInvalidField() throws Exception {
		register(" ", "not-an-email", "short")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors.name").exists())
			.andExpect(jsonPath("$.errors.email").exists())
			.andExpect(jsonPath("$.errors.password").exists());
	}

	@Test
	void registerRejectsPasswordsOverTheBcryptLimitInBytes() throws Exception {
		register("Ana", "ana@test.example", "ñ".repeat(37))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.password").exists());
	}

	@Test
	void loginAcceptsTheRightPassword() throws Exception {
		register("Ana", "ana@test.example", PASSWORD);

		String body = login("ANA@test.example", PASSWORD)
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();

		me(JsonPath.read(body, "$.accessToken")).andExpect(status().isOk());
	}

	@Test
	void loginGivesTheSameAnswerForAWrongPasswordAndAnUnknownEmail() throws Exception {
		register("Ana", "ana@test.example", PASSWORD);

		for (ResultActions attempt : new ResultActions[] { login("ana@test.example", "wrong-password"),
				login("ana@test.example", "x".repeat(100)), login("nobody@test.example", PASSWORD) }) {
			attempt.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
		}
	}

	@Test
	void protectedEndpointsRejectMissingTamperedAndExpiredTokens() throws Exception {
		mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
		me("not.a.token").andExpect(status().isUnauthorized());
		me(token("user", Instant.now().minusSeconds(600))).andExpect(status().isUnauthorized());
	}

	@Test
	void accountEndpointsRejectTokensWithoutTheUserScope() throws Exception {
		me(token("guest", Instant.now().plusSeconds(600))).andExpect(status().isForbidden());
	}

	@Test
	void corsAllowsOnlyTheFrontend() throws Exception {
		mvc.perform(preflight(frontendUrl))
			.andExpect(status().isOk())
			.andExpect(header().string("Access-Control-Allow-Origin", frontendUrl));
		mvc.perform(preflight("https://evil.example")).andExpect(status().isForbidden());
	}

	private static RequestBuilder preflight(String origin) {
		return options("/api/auth/login").header("Origin", origin)
			.header("Access-Control-Request-Method", "POST")
			.header("Access-Control-Request-Headers", "content-type");
	}

	private String token(String scope, Instant expiresAt) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject("00000000-0000-0000-0000-000000000001")
			.issuedAt(expiresAt.minusSeconds(3600))
			.expiresAt(expiresAt)
			.claim("scope", scope)
			.build();
		return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
			.getTokenValue();
	}

	private ResultActions register(String name, String email, String password) throws Exception {
		return postJson("/api/auth/register", """
				{"name": "%s", "email": "%s", "password": "%s"}""".formatted(name, email, password));
	}

	private ResultActions login(String email, String password) throws Exception {
		return postJson("/api/auth/login", """
				{"email": "%s", "password": "%s"}""".formatted(email, password));
	}

	private ResultActions postJson(String path, String json) throws Exception {
		return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private ResultActions me(String token) throws Exception {
		return mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token));
	}

}
