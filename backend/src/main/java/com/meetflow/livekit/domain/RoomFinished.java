package com.meetflow.livekit.domain;

import java.time.Instant;
import java.util.UUID;

/** The room stayed empty for too long or was closed. */
public record RoomFinished(UUID meetingId, Instant at) {
}
