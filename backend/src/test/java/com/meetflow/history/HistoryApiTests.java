package com.meetflow.history;

import java.time.Instant;
import java.util.UUID;

import com.meetflow.ApiTestBase;
import com.meetflow.livekit.domain.ParticipantJoinedRoom;
import com.meetflow.livekit.domain.ParticipantLeftRoom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Connections are simulated with the events that LiveKit's webhooks publish. */
class HistoryApiTests extends ApiTestBase {

	private static final Instant TEN = Instant.parse("2026-12-30T10:00:00Z");

	@Autowired
	private ApplicationEventPublisher events;

	private String ana;

	private String luis;

	@BeforeEach
	void createAccounts() throws Exception {
		ana = register("Ana", "ana@test.example");
		luis = register("Luis", "luis@test.example");
	}

	@Test
	void theHostSeesWhoEnteredAndWhoWasRejected() throws Exception {
		String meeting = startMeeting("Daily", TEN);
		String luisId = enter(meeting, luis, null, TEN.plusSeconds(60));
		enter(meeting, null, "Begoña", TEN.plusSeconds(120));
		decide(meeting, participantId(join(meeting, null, "Jorge")), "reject");
		join(meeting, null, "Never answered");
		decide(meeting, participantId(join(meeting, null, "Never connected")), "approve");
		leave(meeting, luisId, TEN.plusSeconds(600));
		end(meeting);

		history(ana).andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(meeting))
			.andExpect(jsonPath("$[0].title").value("Daily"))
			.andExpect(jsonPath("$[0].role").value("HOST"))
			.andExpect(jsonPath("$[0].startedAt").value("2026-12-30T10:00:00Z"))
			.andExpect(jsonPath("$[0].endedAt").isNotEmpty())
			.andExpect(jsonPath("$[0].participantCount").value(3));
		detail(meeting, ana).andExpect(status().isOk())
			.andExpect(jsonPath("$.code").isNotEmpty())
			.andExpect(jsonPath("$.participants[*].name").value(contains("Ana", "Luis", "Begoña", "Jorge")))
			.andExpect(jsonPath("$.participants[*].role")
				.value(contains("HOST", "PARTICIPANT", "PARTICIPANT", "PARTICIPANT")))
			.andExpect(jsonPath("$.participants[*].status").value(contains("LEFT", "LEFT", "LEFT", "REJECTED")))
			.andExpect(jsonPath("$.participants[*].guest").value(contains(false, false, true, true)))
			.andExpect(jsonPath("$.participants[1].joinedAt").value("2026-12-30T10:01:00Z"))
			.andExpect(jsonPath("$.participants[1].leftAt").value("2026-12-30T10:10:00Z"))
			.andExpect(jsonPath("$.participants[2].leftAt").isNotEmpty())
			.andExpect(jsonPath("$.participants[3].joinedAt").isEmpty())
			.andExpect(jsonPath("$.participants[3].leftAt").isEmpty());
	}

	@Test
	void onlyWhoeverEnteredHasTheMeetingInTheirHistory() throws Exception {
		String carla = register("Carla", "carla@test.example");
		String meeting = startMeeting("Daily", TEN);
		enter(meeting, luis, null, TEN);
		decide(meeting, participantId(join(meeting, carla, null)), "reject");
		end(meeting);

		history(luis).andExpect(jsonPath("$[*].role").value(contains("PARTICIPANT")));
		detail(meeting, luis).andExpect(status().isOk()).andExpect(jsonPath("$.participants.length()").value(3));
		history(carla).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
		assertMissing(detail(meeting, carla));
		assertMissing(detail(meeting, register("Pedro", "pedro@test.example")));
		assertMissing(detail(UUID.randomUUID().toString(), ana));
	}

	@Test
	void anAccountThatCameBackCountsOnce() throws Exception {
		String meeting = startMeeting("Daily", TEN);
		leave(meeting, enter(meeting, luis, null, TEN.plusSeconds(60)), TEN.plusSeconds(120));
		enter(meeting, luis, null, TEN.plusSeconds(180));
		end(meeting);

		history(luis).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].participantCount").value(2));
		detail(meeting, luis).andExpect(jsonPath("$.participants[*].name").value(contains("Ana", "Luis", "Luis")));
	}

	@Test
	void onlyEndedMeetingsAreListedLatestFirst() throws Exception {
		create("Scheduled");
		perform(post("/api/meetings/{id}/cancel", create("Cancelled")), ana).andExpect(status().isOk());
		String live = startMeeting("Live", TEN);
		end(startMeeting("Yesterday", TEN.minusSeconds(86_400)));
		end(startMeeting("Today", TEN));

		history(ana).andExpect(jsonPath("$[*].title").value(contains("Today", "Yesterday")));
		assertMissing(detail(live, ana));
	}

	@Test
	void theHistoryNeedsAnAccount() throws Exception {
		String meeting = startMeeting("Daily", TEN);
		String guest = read(join(meeting, null, "Begoña"), "$.guestToken.accessToken");

		history(null).andExpect(status().isUnauthorized());
		detail(meeting, null).andExpect(status().isUnauthorized());
		history(guest).andExpect(status().isForbidden());
		detail(meeting, guest).andExpect(status().isForbidden());
	}

	private String create(String title) throws Exception {
		return read(perform(json(post("/api/meetings"), "{\"title\": \"%s\"}".formatted(title)), ana), "$.id");
	}

	/** A live meeting hosted by Ana, who is already in the room. */
	private String startMeeting(String title, Instant at) throws Exception {
		String meeting = create(title);
		perform(post("/api/meetings/{id}/open", meeting), ana).andExpect(status().isOk());
		connect(meeting, participantId(join(meeting, ana, null)), at);
		return meeting;
	}

	private void end(String meeting) throws Exception {
		perform(post("/api/meetings/{id}/end", meeting), ana).andExpect(status().isOk());
	}

	/** @return the id of the participant, already approved and connected */
	private String enter(String meeting, String token, String guestName, Instant at) throws Exception {
		String id = participantId(join(meeting, token, guestName));
		decide(meeting, id, "approve");
		connect(meeting, id, at);
		return id;
	}

	private ResultActions join(String meeting, String token, String guestName) throws Exception {
		String body = (guestName != null) ? "{\"name\": \"%s\"}".formatted(guestName) : "{}";
		return perform(json(post("/api/meetings/{id}/join-requests", meeting), body), token)
			.andExpect(status().isOk());
	}

	private void decide(String meeting, String participantId, String decision) throws Exception {
		perform(post("/api/meetings/{id}/join-requests/{participantId}/{decision}", meeting, participantId, decision),
				ana).andExpect(status().isOk());
	}

	private void connect(String meeting, String participantId, Instant at) {
		events.publishEvent(
				new ParticipantJoinedRoom(UUID.fromString(meeting), UUID.fromString(participantId), participantId, at));
	}

	private void leave(String meeting, String participantId, Instant at) {
		events.publishEvent(new ParticipantLeftRoom(UUID.fromString(meeting), UUID.fromString(participantId),
				participantId, false, at));
	}

	private ResultActions history(String token) throws Exception {
		return perform(get("/api/meetings/history"), token);
	}

	private ResultActions detail(String meeting, String token) throws Exception {
		return perform(get("/api/meetings/history/{id}", meeting), token);
	}

	private static void assertMissing(ResultActions result) throws Exception {
		result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("MEETING_NOT_FOUND"));
	}

	private static String participantId(ResultActions joined) throws Exception {
		return read(joined, "$.participant.id");
	}

}
