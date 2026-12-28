package com.meetflow.livekit.domain;

import java.util.UUID;

/** Audio and video server. Each meeting has one room, and participants are identified by their id. */
public interface MediaServerGateway {

	/** @param role visible to everyone in the room as the {@code role} attribute */
	MediaAccess issueAccess(UUID meetingId, UUID participantId, String name, String role);

	void removeParticipant(UUID meetingId, UUID participantId);

	/** Disconnects everyone. Does nothing if the room does not exist. */
	void closeRoom(UUID meetingId);

}
