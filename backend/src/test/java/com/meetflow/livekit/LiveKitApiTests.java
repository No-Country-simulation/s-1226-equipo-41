package com.meetflow.livekit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.meetflow.ApiTestBase;
import com.meetflow.livekit.domain.MediaServerGateway;
import com.meetflow.participant.application.RoomPresenceService;
import io.livekit.server.AccessToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Plays the part of LiveKit by sending signed webhooks; no media server is needed. */
class LiveKitApiTests extends ApiTestBase {

	private static final Instant NOW = Instant.now();

	@MockitoSpyBean
	private MediaServerGateway mediaServer;

	@Autowired
	private RoomPresenceService presence;

	@Value("${livekit.api-key}")
	private String apiKey;

	@Value("${livekit.api-secret}")
	private String apiSecret;

	private String host;

	private String hostId;

	private String guest;

	private String guestId;

	private String meeting;

	private String code;

	@BeforeEach
	void openMeetingWithAGuest() throws Exception {
		doNothing().when(mediaServer).removeParticipant(any(), any());
		host = register("Ana", "ana@test.example");
		ResultActions created = perform(json(post("/api/meetings"), "{\"title\": \"Daily\"}"), host);
		meeting = read(created, "$.id");
		code = read(created, "$.code");
		perform(post("/api/meetings/{id}/open", meeting), host);
		hostId = read(perform(post("/api/meetings/{id}/join-requests", meeting), host), "$.participant.id");
		ResultActions request = perform(
				json(post("/api/meetings/{id}/join-requests", meeting), "{\"name\": \"Begoña\"}"), null);
		guest = read(request, "$.guestToken.accessToken");
		guestId = read(request, "$.participant.id");
	}

	@Test
	void anApprovedGuestGetsATokenForThatRoomOnly() throws Exception {
		mediaToken(guest).andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("INVALID_PARTICIPANT_STATE"));
		approveGuest();

		ResultActions result = mediaToken(guest).andExpect(status().isOk()).andExpect(jsonPath("$.url").isNotEmpty());

		DecodedJWT token = JWT.require(Algorithm.HMAC256(apiSecret)).withIssuer(apiKey).build()
			.verify(read(result, "$.token"));
		assertThat(token.getSubject()).isEqualTo(guestId);
		assertThat(token.getClaim("name").asString()).isEqualTo("Begoña");
		assertThat(token.getClaim("attributes").asMap()).containsEntry("role", "PARTICIPANT");
		assertThat(token.getClaim("video").asMap()).containsEntry("room", meeting)
			.containsEntry("roomJoin", true)
			.containsEntry("canPublishData", false)
			.doesNotContainKeys("roomAdmin", "roomCreate", "roomList");
		assertThat(token.getExpiresAtAsInstant()).isBefore(Instant.now().plus(Duration.ofMinutes(6)));
	}

	@Test
	void onlyParticipantsOfAnOpenMeetingGetATokenForTheRoom() throws Exception {
		mediaToken(null).andExpect(status().isUnauthorized());
		mediaToken(register("Luis", "luis@test.example")).andExpect(status().isNotFound());
		mediaToken(host).andExpect(status().isOk());

		perform(post("/api/meetings/{id}/cancel", meeting), host).andExpect(status().isOk());
		mediaToken(host).andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("INVALID_MEETING_STATE"));
	}

	@Test
	void theMeetingIsLiveWhenTheHostEnters() throws Exception {
		approveGuest();
		joined(guestId, "g1", NOW);
		assertMeeting("WAITING");
		assertStatus(guest, "CONNECTED");

		joined(hostId, "h1", NOW);
		assertMeeting("LIVE");
		joined(hostId, "h1", NOW);
		joined(hostId, "h2", NOW);
		assertMeeting("LIVE");
	}

	@Test
	void aLostConnectionCanComeBackButLeavingIsFinal() throws Exception {
		approveGuest();
		joined(guestId, "g1", NOW);

		left(guestId, "g1", "SIGNAL_CLOSE", NOW);
		assertStatus(guest, "RECONNECTING");
		mediaToken(guest).andExpect(status().isOk());
		joined(guestId, "g2", NOW);
		assertStatus(guest, "CONNECTED");
		left(guestId, "g1", "DUPLICATE_IDENTITY", NOW);
		assertStatus(guest, "CONNECTED");

		left(guestId, "g2", "CLIENT_INITIATED", NOW);
		assertStatus(guest, "LEFT");
		mediaToken(guest).andExpect(status().isConflict());
		verify(mediaServer, never()).removeParticipant(any(), any());
	}

	@Test
	void repeatedWebhooksDoNotBringAnyoneBack() throws Exception {
		approveGuest();
		joined(guestId, "g1", NOW);
		left(guestId, "g1", "CLIENT_INITIATED", NOW);

		joined(guestId, "g1", NOW);

		assertStatus(guest, "LEFT");
	}

	@Test
	void theGracePeriodExpires() throws Exception {
		approveGuest();
		joined(guestId, "g1", NOW.minusSeconds(600));
		joined(hostId, "h1", NOW.minusSeconds(600));
		left(guestId, "g1", "CONNECTION_TIMEOUT", NOW.minusSeconds(121));
		left(hostId, "h1", "CONNECTION_TIMEOUT", NOW.minusSeconds(60));

		presence.expireReconnections();

		assertStatus(guest, "LEFT");
		assertStatus(host, "RECONNECTING");
	}

	@Test
	void whoeverIsNotAllowedInTheRoomIsRemoved() throws Exception {
		joined(guestId, "g1", NOW);

		verify(mediaServer).removeParticipant(UUID.fromString(meeting), UUID.fromString(guestId));
		assertStatus(guest, "REQUESTED");
	}

	@Test
	void nobodyEntersAfterTheMeetingEnds() throws Exception {
		approveGuest();
		joined(hostId, "h1", NOW);
		joined(guestId, "g1", NOW);

		perform(post("/api/meetings/{id}/end", meeting), host).andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ENDED"));
		assertStatus(guest, "LEFT");
		assertStatus(host, "LEFT");
		left(guestId, "g1", "ROOM_DELETED", NOW);

		joined(guestId, "g2", NOW);
		verify(mediaServer).removeParticipant(UUID.fromString(meeting), UUID.fromString(guestId));
	}

	@Test
	void anAbandonedMeetingEnds() throws Exception {
		joined(hostId, "h1", NOW);
		left(hostId, "h1", "SIGNAL_CLOSE", NOW);

		webhook("""
				{"event": "room_finished", "room": {"name": "%s"}, "createdAt": "%d"}"""
			.formatted(meeting, NOW.getEpochSecond())).andExpect(status().isOk());

		assertMeeting("ENDED");
		assertStatus(host, "LEFT");
	}

	@Test
	void anEmptyRoomDoesNotEndAMeetingThatHasNotStarted() throws Exception {
		webhook("""
				{"event": "room_finished", "room": {"name": "%s"}}""".formatted(meeting)).andExpect(status().isOk());

		assertMeeting("WAITING");
	}

	@Test
	void roomsFromOtherProjectsAreIgnored() throws Exception {
		joined(UUID.randomUUID().toString(), "x1", NOW);
		webhook("""
				{"event": "participant_joined", "room": {"name": "demo"}, "participant": {"identity": "bob"}}""")
			.andExpect(status().isOk());
		webhook("""
				{"event": "track_published", "somethingNew": true}""").andExpect(status().isOk());

		verify(mediaServer, never()).removeParticipant(any(), any());
	}

	@Test
	void unsignedAndTamperedWebhooksAreRejected() throws Exception {
		approveGuest();
		String body = event("participant_joined", guestId, "g1", "UNKNOWN_REASON", NOW);

		mvc.perform(post("/api/livekit/webhook").content(body)).andExpect(status().isUnauthorized());
		mvc.perform(post("/api/livekit/webhook").content(body).header("Authorization", "nope"))
			.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/livekit/webhook").content(body).header("Authorization", sign(body + " ", apiSecret)))
			.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/livekit/webhook").content(body)
			.header("Authorization", sign(body, "another-secret-of-at-least-32-characters")))
			.andExpect(status().isUnauthorized());
		assertStatus(guest, "APPROVED");
	}

	private void approveGuest() throws Exception {
		perform(post("/api/meetings/{id}/join-requests/{participantId}/approve", meeting, guestId), host)
			.andExpect(status().isOk());
	}

	private ResultActions mediaToken(String token) throws Exception {
		return perform(post("/api/meetings/{id}/participants/me/media-token", meeting), token);
	}

	private void assertStatus(String token, String expected) throws Exception {
		perform(get("/api/meetings/{id}/participants/me", meeting), token)
			.andExpect(jsonPath("$.status").value(expected));
	}

	private void assertMeeting(String expected) throws Exception {
		mvc.perform(get("/api/meetings/by-code/{code}", code)).andExpect(jsonPath("$.status").value(expected));
	}

	private void joined(String participantId, String session, Instant at) throws Exception {
		webhook(event("participant_joined", participantId, session, "UNKNOWN_REASON", at)).andExpect(status().isOk());
	}

	private void left(String participantId, String session, String reason, Instant at) throws Exception {
		webhook(event("participant_left", participantId, session, reason, at)).andExpect(status().isOk());
	}

	private String event(String name, String participantId, String session, String reason, Instant at) {
		return """
				{"event": "%s", "id": "EV_1", "createdAt": "%d", "room": {"sid": "RM_1", "name": "%s"},
				"participant": {"sid": "%s", "identity": "%s", "name": "Begoña", "disconnectReason": "%s"}}"""
			.formatted(name, at.getEpochSecond(), meeting, session, participantId, reason);
	}

	private ResultActions webhook(String body) throws Exception {
		return mvc.perform(post("/api/livekit/webhook").contentType("application/webhook+json").content(body)
			.header("Authorization", sign(body, apiSecret)));
	}

	private String sign(String body, String secret) throws Exception {
		byte[] hash = MessageDigest.getInstance("SHA-256").digest(body.getBytes(StandardCharsets.UTF_8));
		AccessToken token = new AccessToken(apiKey, secret);
		token.setSha256(Base64.getEncoder().encodeToString(hash));
		return token.toJwt();
	}

}
