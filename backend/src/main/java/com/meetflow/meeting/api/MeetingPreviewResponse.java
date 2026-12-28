package com.meetflow.meeting.api;

import java.time.Instant;
import java.util.UUID;

import com.meetflow.meeting.domain.Meeting;
import com.meetflow.meeting.domain.MeetingStatus;

/**
 * What anyone with the code can see before joining.
 *
 * @param host whether the caller is the host of the meeting
 */
record MeetingPreviewResponse(UUID id, String code, String title, MeetingStatus status, Instant scheduledAt,
		boolean host) {

	static MeetingPreviewResponse from(Meeting meeting, boolean host) {
		return new MeetingPreviewResponse(meeting.getId(), meeting.getCode(), meeting.getTitle(),
				meeting.getStatus(), meeting.getScheduledAt(), host);
	}

}
