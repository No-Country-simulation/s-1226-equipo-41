package com.meetflow.meeting;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import com.meetflow.meeting.domain.MeetingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Needs a PostgreSQL reachable with the DB_* variables; every test rolls back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MeetingApiTests {

	private static final Instant TOMORROW = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private MeetingRepository meetings;

	private String host;

	private String other;

	@BeforeEach
	void registerUsers() throws Exception {
		host = register("host@test.example");
		other = register("other@test.example");
	}

	@Test
	void createsAScheduledMeetingWithACode() throws Exception {
		create("  Daily  ", TOMORROW)
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.title").value("Daily"))
			.andExpect(jsonPath("$.status").value("SCHEDULED"))
			.andExpect(jsonPath("$.scheduledAt").value(TOMORROW.toString()))
			.andExpect(jsonPath("$.code").isString());
	}

	@Test
	void createsAMeetingToStartNow() throws Exception {
		create("Now", null).andExpect(status().isCreated()).andExpect(jsonPath("$.scheduledAt").isEmpty());
	}

	@Test
	void rejectsInvalidMeetings() throws Exception {
		create(" ", TOMORROW).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.title").exists());
		create("Past", Instant.now().minusSeconds(60))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors.scheduledAt").exists());
	}

	@Test
	void upcomingListsOnlyTheHostsPendingMeetingsSoonestFirst() throws Exception {
		create("Later", TOMORROW.plusSeconds(60));
		create("Sooner", TOMORROW);
		create("Now", null);
		perform(post("/api/meetings/{id}/cancel", id(create("Cancelled", TOMORROW))), host);

		perform(get("/api/meetings/upcoming"), host)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].title", contains("Now", "Sooner", "Later")));
		perform(get("/api/meetings/upcoming"), other).andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void anyoneCanPreviewAMeetingByItsCode() throws Exception {
		String code = JsonPath.read(body(create("Daily", TOMORROW)), "$.code");

		mvc.perform(get("/api/meetings/by-code/{code}", code.toUpperCase()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Daily"))
			.andExpect(jsonPath("$.host").value(false));
		perform(get("/api/meetings/by-code/{code}", code), host).andExpect(jsonPath("$.host").value(true));
		perform(get("/api/meetings/by-code/{code}", code), other).andExpect(jsonPath("$.host").value(false));
		mvc.perform(get("/api/meetings/by-code/{code}", "nope"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("MEETING_NOT_FOUND"));
	}

	@Test
	void editsTitleAndDate() throws Exception {
		String id = id(create("Daily", TOMORROW));

		edit(id, "Weekly", TOMORROW.plusSeconds(3600), host)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Weekly"))
			.andExpect(jsonPath("$.scheduledAt").value(TOMORROW.plusSeconds(3600).toString()));
		edit(id, "Weekly", null, host)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.scheduledAt").exists());
	}

	@Test
	void anOpenMeetingCannotBeEditedButCanBeCancelled() throws Exception {
		String id = id(create("Daily", TOMORROW));

		action(id, "open", host).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("WAITING"));
		edit(id, "Weekly", TOMORROW, host)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("INVALID_MEETING_STATE"));
		action(id, "cancel", host).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
		action(id, "open", host).andExpect(status().isConflict());
	}

	@Test
	void theHostEndsALiveMeeting() throws Exception {
		String id = id(create("Now", null));
		action(id, "end", host).andExpect(status().isConflict());
		action(id, "open", host);
		meetings.findById(UUID.fromString(id)).orElseThrow().start(Instant.now());

		action(id, "end", host)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ENDED"))
			.andExpect(jsonPath("$.endedAt").isNotEmpty());
	}

	@Test
	void onlyTheHostManagesTheMeeting() throws Exception {
		String id = id(create("Daily", TOMORROW));

		edit(id, "Hacked", TOMORROW, other).andExpect(status().isForbidden());
		for (String action : new String[] { "open", "end", "cancel" }) {
			action(id, action, other)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("NOT_MEETING_HOST"));
			mvc.perform(post("/api/meetings/{id}/" + action, id)).andExpect(status().isUnauthorized());
			action(UUID.randomUUID().toString(), action, host).andExpect(status().isNotFound());
		}
		mvc.perform(get("/api/meetings/upcoming")).andExpect(status().isUnauthorized());
	}

	private String register(String email) throws Exception {
		return JsonPath.read(body(mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"name": "Test", "email": "%s", "password": "correct-horse"}""".formatted(email)))),
				"$.accessToken");
	}

	private ResultActions create(String title, Instant scheduledAt) throws Exception {
		return perform(post("/api/meetings").contentType(MediaType.APPLICATION_JSON).content(json(title, scheduledAt)),
				host);
	}

	private ResultActions edit(String id, String title, Instant scheduledAt, String token) throws Exception {
		return perform(put("/api/meetings/{id}", id).contentType(MediaType.APPLICATION_JSON)
			.content(json(title, scheduledAt)), token);
	}

	private ResultActions action(String id, String action, String token) throws Exception {
		return perform(post("/api/meetings/{id}/" + action, id), token);
	}

	private ResultActions perform(MockHttpServletRequestBuilder request, String token) throws Exception {
		return mvc.perform(request.header("Authorization", "Bearer " + token));
	}

	private static String json(String title, Instant scheduledAt) {
		return """
				{"title": "%s", "scheduledAt": %s}""".formatted(title,
				(scheduledAt != null) ? "\"" + scheduledAt + "\"" : null);
	}

	private static String id(ResultActions result) throws Exception {
		return JsonPath.read(body(result), "$.id");
	}

	private static String body(ResultActions result) throws Exception {
		return result.andReturn().getResponse().getContentAsString();
	}

}
