package com.meetflow.meeting.domain;

import java.time.Instant;
import java.util.UUID;

/** The meeting ended or was cancelled: nobody can stay in the room. */
public record MeetingClosed(UUID meetingId, Instant at) {
}
