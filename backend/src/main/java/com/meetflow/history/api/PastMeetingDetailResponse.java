package com.meetflow.history.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.meetflow.history.application.PastMeetingDetail;
import com.meetflow.meeting.domain.Meeting;
import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantRole;
import com.meetflow.participant.domain.ParticipantStatus;

record PastMeetingDetailResponse(UUID id, String code, String title, Instant startedAt, Instant endedAt,
		List<Attendee> participants) {

	/**
	 * @param status {@code LEFT} for whoever was in the room, {@code REJECTED} for whoever was not let in
	 * @param joinedAt null when rejected, as well as {@code leftAt}
	 */
	record Attendee(UUID id, String name, ParticipantRole role, ParticipantStatus status, boolean guest,
			Instant joinedAt, Instant leftAt) {

		static Attendee from(Participant participant) {
			return new Attendee(participant.getId(), participant.getDisplayName(), participant.getRole(),
					participant.getStatus(), participant.isGuest(), participant.getJoinedAt(),
					participant.getLeftAt());
		}

	}

	static PastMeetingDetailResponse from(PastMeetingDetail detail) {
		Meeting meeting = detail.meeting();
		return new PastMeetingDetailResponse(meeting.getId(), meeting.getCode(), meeting.getTitle(),
				meeting.getStartedAt(), meeting.getEndedAt(),
				detail.participants().stream().map(Attendee::from).toList());
	}

}
