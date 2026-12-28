package com.meetflow.lobby;

import java.util.UUID;

import com.meetflow.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LobbyApiTests extends ApiTestBase {

	private String host;

	private String luis;

	private String meeting;

	@BeforeEach
	void openMeeting() throws Exception {
		host = register("Ana", "ana@test.example");
		luis = register("Luis", "luis@test.example");
		meeting = createMeeting();
		meetingAction("open").andExpect(status().isOk());
	}

	@Test
	void aGuestWaitsUntilTheHostApproves() throws Exception {
		ResultActions request = join(meeting, "  Jorge ", null)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.participant.name").value("Jorge"))
			.andExpect(jsonPath("$.participant.role").value("PARTICIPANT"))
			.andExpect(jsonPath("$.participant.status").value("REQUESTED"))
			.andExpect(jsonPath("$.participant.guest").value(true))
			.andExpect(jsonPath("$.guestToken.expiresAt").isNotEmpty());
		String guest = read(request, "$.guestToken.accessToken");
		String id = read(request, "$.participant.id");

		me(meeting, guest).andExpect(jsonPath("$.status").value("REQUESTED"));
		decide(meeting, id, "approve", host).andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("APPROVED"));
		me(meeting, guest).andExpect(jsonPath("$.status").value("APPROVED"));
		pending(host).andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void anAccountJoinsWithItsOwnName() throws Exception {
		join(meeting, "Someone else", luis)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.participant.name").value("Luis"))
			.andExpect(jsonPath("$.participant.guest").value(false))
			.andExpect(jsonPath("$.guestToken").isEmpty());
		me(meeting, luis).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REQUESTED"));
	}

	@Test
	void theHostJoinsWithoutWaiting() throws Exception {
		perform(post("/api/meetings/{id}/join-requests", meeting), host)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.participant.role").value("HOST"))
			.andExpect(jsonPath("$.participant.status").value("APPROVED"));
		pending(host).andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void askingAgainKeepsTheSamePlaceWhileItIsActive() throws Exception {
		assertThat(participantId(join(meeting, null, luis))).isEqualTo(participantId(join(meeting, null, luis)));
		assertThat(participantId(join(meeting, null, host))).isEqualTo(participantId(join(meeting, null, host)));

		ResultActions request = join(meeting, "Jorge", null);
		String guest = read(request, "$.guestToken.accessToken");
		assertThat(participantId(join(meeting, null, guest))).isEqualTo(participantId(request));

		// Without the token there is no way to know it is the same guest
		assertThat(participantId(join(meeting, "Jorge", null))).isNotEqualTo(participantId(request));
	}

	@Test
	void aRejectedPersonCanAskAgain() throws Exception {
		String first = participantId(join(meeting, null, luis));
		decide(meeting, first, "reject", host).andExpect(jsonPath("$.status").value("REJECTED"));
		me(meeting, luis).andExpect(jsonPath("$.status").value("REJECTED"));

		assertThat(participantId(join(meeting, null, luis))).isNotEqualTo(first);
		me(meeting, luis).andExpect(jsonPath("$.status").value("REQUESTED"));
	}

	@Test
	void theHostSeesPendingRequestsOldestFirst() throws Exception {
		join(meeting, "First", null);
		join(meeting, null, luis);
		String rejected = participantId(join(meeting, "Rejected", null));
		decide(meeting, rejected, "reject", host);

		pending(host).andExpect(status().isOk()).andExpect(jsonPath("$[*].name", contains("First", "Luis")));
	}

	@Test
	void guestsNeedAValidName() throws Exception {
		for (String name : new String[] { null, " ", "x".repeat(81) }) {
			join(meeting, name, null).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors.name").exists());
		}
	}

	@Test
	void nobodyJoinsWhileTheRoomIsNotOpen() throws Exception {
		String scheduled = createMeeting();
		join(scheduled, "Jorge", null).andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("INVALID_MEETING_STATE"));
		join(scheduled, null, host).andExpect(status().isConflict());

		String id = participantId(join(meeting, "Jorge", null));
		meetingAction("cancel").andExpect(status().isOk());
		join(meeting, "Marta", null).andExpect(status().isConflict());
		decide(meeting, id, "approve", host).andExpect(status().isConflict());
		join(UUID.randomUUID().toString(), "Jorge", null).andExpect(status().isNotFound());
	}

	@Test
	void aRequestIsDecidedOnlyOnce() throws Exception {
		String id = participantId(join(meeting, "Jorge", null));
		decide(meeting, id, "reject", host).andExpect(status().isOk());

		decide(meeting, id, "approve", host).andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("INVALID_PARTICIPANT_STATE"));
	}

	@Test
	void onlyTheHostSeesAndDecidesRequests() throws Exception {
		ResultActions request = join(meeting, "Jorge", null);
		String id = participantId(request);
		String guest = read(request, "$.guestToken.accessToken");

		pending(luis).andExpect(status().isForbidden());
		pending(guest).andExpect(status().isForbidden());
		pending(null).andExpect(status().isUnauthorized());
		for (String decision : new String[] { "approve", "reject" }) {
			decide(meeting, id, decision, luis).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("NOT_MEETING_HOST"));
			decide(meeting, id, decision, guest).andExpect(status().isForbidden());
			decide(meeting, id, decision, null).andExpect(status().isUnauthorized());
		}
		me(meeting, guest).andExpect(jsonPath("$.status").value("REQUESTED"));
	}

	@Test
	void aHostCannotDecideRequestsOfAnotherMeeting() throws Exception {
		String id = participantId(join(meeting, "Jorge", null));
		String other = read(perform(json(post("/api/meetings"), "{\"title\": \"Other\"}"), luis), "$.id");
		perform(post("/api/meetings/{id}/open", other), luis).andExpect(status().isOk());

		decide(other, id, "approve", luis).andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("PARTICIPANT_NOT_FOUND"));
	}

	@Test
	void aGuestTokenIsLimitedToItsMeeting() throws Exception {
		String guest = read(join(meeting, "Jorge", null), "$.guestToken.accessToken");
		String other = createMeeting();
		perform(post("/api/meetings/{id}/open", other), host);

		me(other, guest).andExpect(status().isNotFound());
		me(meeting, null).andExpect(status().isUnauthorized());
		me(meeting, luis).andExpect(status().isNotFound());
		perform(get("/api/auth/me"), guest).andExpect(status().isForbidden());
		perform(json(post("/api/meetings"), "{\"title\": \"Mine\"}"), guest).andExpect(status().isForbidden());
		join(other, "Jorge", guest).andExpect(status().isOk())
			.andExpect(jsonPath("$.participant.status").value("REQUESTED"));
	}

	private String createMeeting() throws Exception {
		return read(perform(json(post("/api/meetings"), "{\"title\": \"Daily\"}"), host), "$.id");
	}

	private ResultActions meetingAction(String action) throws Exception {
		return perform(post("/api/meetings/{id}/" + action, meeting), host);
	}

	private ResultActions join(String meetingId, String name, String token) throws Exception {
		String body = (name != null) ? "{\"name\": \"%s\"}".formatted(name) : "{}";
		return perform(json(post("/api/meetings/{id}/join-requests", meetingId), body), token);
	}

	private ResultActions pending(String token) throws Exception {
		return perform(get("/api/meetings/{id}/join-requests", meeting), token);
	}

	private ResultActions decide(String meetingId, String participantId, String decision, String token)
			throws Exception {
		return perform(post("/api/meetings/{id}/join-requests/{participantId}/" + decision, meetingId, participantId),
				token);
	}

	private ResultActions me(String meetingId, String token) throws Exception {
		return perform(get("/api/meetings/{id}/participants/me", meetingId), token);
	}

	private static String participantId(ResultActions result) throws Exception {
		return read(result, "$.participant.id");
	}

}
