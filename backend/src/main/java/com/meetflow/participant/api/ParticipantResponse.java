package com.meetflow.participant.api;

import java.time.Instant;
import java.util.UUID;

import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantRole;
import com.meetflow.participant.domain.ParticipantStatus;

public record ParticipantResponse(UUID id, String name, ParticipantRole role, ParticipantStatus status,
		boolean guest, Instant requestedAt) {

	public static ParticipantResponse from(Participant participant) {
		return new ParticipantResponse(participant.getId(), participant.getDisplayName(), participant.getRole(),
				participant.getStatus(), participant.isGuest(), participant.getRequestedAt());
	}

}
