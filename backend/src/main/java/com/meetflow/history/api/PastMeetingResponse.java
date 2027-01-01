package com.meetflow.history.api;

import java.time.Instant;
import java.util.UUID;

import com.meetflow.history.domain.PastMeeting;
import com.meetflow.meeting.domain.Meeting;
import com.meetflow.participant.domain.ParticipantRole;

/** @param role what the caller was in the meeting */
record PastMeetingResponse(UUID id, String title, ParticipantRole role, Instant startedAt, Instant endedAt,
		long participantCount) {

	static PastMeetingResponse from(PastMeeting past, UUID userId) {
		Meeting meeting = past.meeting();
		return new PastMeetingResponse(meeting.getId(), meeting.getTitle(),
				meeting.isHostedBy(userId) ? ParticipantRole.HOST : ParticipantRole.PARTICIPANT,
				meeting.getStartedAt(), meeting.getEndedAt(), past.participantCount());
	}

}
