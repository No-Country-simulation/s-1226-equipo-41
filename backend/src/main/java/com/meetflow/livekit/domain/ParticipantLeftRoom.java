package com.meetflow.livekit.domain;

import java.time.Instant;
import java.util.UUID;

/** @param lostConnection false when the participant chose to leave or was removed */
public record ParticipantLeftRoom(UUID meetingId, UUID participantId, String sessionId, boolean lostConnection,
		Instant at) {
}
