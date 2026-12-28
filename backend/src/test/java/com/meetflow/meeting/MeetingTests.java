package com.meetflow.meeting;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import com.meetflow.meeting.domain.InvalidMeetingStateException;
import com.meetflow.meeting.domain.Meeting;
import com.meetflow.meeting.domain.MeetingCode;
import com.meetflow.meeting.domain.MeetingStatus;
import com.meetflow.meeting.domain.ScheduledInThePastException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class MeetingTests {

	private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");

	private static final Instant TOMORROW = NOW.plusSeconds(86_400);

	@Test
	void eachActionIsAllowedOnlyFromItsStates() {
		assertAllowedFrom(meeting -> meeting.edit("New", TOMORROW, NOW), EnumSet.of(MeetingStatus.SCHEDULED));
		assertAllowedFrom(Meeting::open, EnumSet.of(MeetingStatus.SCHEDULED));
		assertAllowedFrom(meeting -> meeting.start(NOW), EnumSet.of(MeetingStatus.WAITING));
		assertAllowedFrom(meeting -> meeting.end(NOW), EnumSet.of(MeetingStatus.LIVE));
		assertAllowedFrom(Meeting::cancel, EnumSet.of(MeetingStatus.SCHEDULED, MeetingStatus.WAITING));
	}

	@Test
	void recordsWhenItStartedAndEnded() {
		Meeting meeting = in(MeetingStatus.ENDED);

		assertThat(meeting.getStartedAt()).isEqualTo(NOW);
		assertThat(meeting.getEndedAt()).isEqualTo(NOW);
	}

	@Test
	void cannotBeScheduledOrMovedToThePast() {
		assertThatExceptionOfType(ScheduledInThePastException.class)
			.isThrownBy(() -> new Meeting("abc234", UUID.randomUUID(), "Daily", NOW, NOW));
		assertThatExceptionOfType(ScheduledInThePastException.class)
			.isThrownBy(() -> in(MeetingStatus.SCHEDULED).edit("Daily", NOW.minusSeconds(1), NOW));
	}

	@Test
	void anOverdueMeetingCanBeRenamed() {
		Meeting meeting = in(MeetingStatus.SCHEDULED);

		meeting.edit("Renamed", TOMORROW, TOMORROW.plusSeconds(60));

		assertThat(meeting.getTitle()).isEqualTo("Renamed");
	}

	@Test
	void codesAreShortAndLowercase() {
		for (int i = 0; i < 1000; i++) {
			assertThat(MeetingCode.random()).matches("[a-z2-9]{6}");
		}
		assertThat(MeetingCode.normalize(" ABC234 ")).isEqualTo("abc234");
	}

	private static void assertAllowedFrom(Consumer<Meeting> action, Set<MeetingStatus> allowed) {
		for (MeetingStatus status : MeetingStatus.values()) {
			Meeting meeting = in(status);
			if (allowed.contains(status)) {
				action.accept(meeting);
			}
			else {
				assertThatExceptionOfType(InvalidMeetingStateException.class).isThrownBy(() -> action.accept(meeting));
				assertThat(meeting.getStatus()).isEqualTo(status);
			}
		}
	}

	private static Meeting in(MeetingStatus status) {
		Meeting meeting = new Meeting("abc234", UUID.randomUUID(), "Daily", TOMORROW, NOW);
		if (status == MeetingStatus.CANCELLED) {
			meeting.cancel();
		}
		if (EnumSet.of(MeetingStatus.WAITING, MeetingStatus.LIVE, MeetingStatus.ENDED).contains(status)) {
			meeting.open();
		}
		if (EnumSet.of(MeetingStatus.LIVE, MeetingStatus.ENDED).contains(status)) {
			meeting.start(NOW);
		}
		if (status == MeetingStatus.ENDED) {
			meeting.end(NOW);
		}
		assertThat(meeting.getStatus()).isEqualTo(status);
		return meeting;
	}

}
