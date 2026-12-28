package com.meetflow.meeting.api;

import java.time.Instant;
import java.util.UUID;

import com.meetflow.meeting.domain.Meeting;
import com.meetflow.meeting.domain.MeetingStatus;

record MeetingResponse(UUID id, String code, String title, MeetingStatus status, Instant scheduledAt,
		Instant startedAt, Instant endedAt) {

	static MeetingResponse from(Meeting meeting) {
		return new MeetingResponse(meeting.getId(), meeting.getCode(), meeting.getTitle(), meeting.getStatus(),
				meeting.getScheduledAt(), meeting.getStartedAt(), meeting.getEndedAt());
	}

}
