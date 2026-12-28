package com.meetflow.livekit.domain;

import java.time.Instant;
import java.util.UUID;

/** @param sessionId changes every time the participant connects again */
public record ParticipantJoinedRoom(UUID meetingId, UUID participantId, String sessionId, Instant at) {
}
