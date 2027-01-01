package com.meetflow.participant.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParticipantRepository {

	Participant save(Participant participant);

	Optional<Participant> findById(UUID id);

	/** The place an account is using in a meeting, see {@link Participant#isActive()}. */
	Optional<Participant> findActive(UUID meetingId, UUID userId);

	/** The last place of an account in a meeting, even if it was rejected or left. */
	Optional<Participant> findLatest(UUID meetingId, UUID userId);

	/** Requests waiting for the host, oldest first. */
	List<Participant> findRequested(UUID meetingId);

	/** Everyone who entered the room, in order of arrival, and then everyone who was rejected. */
	List<Participant> findAttendance(UUID meetingId);

	/** Participants connected or reconnecting, locked until the transaction ends. */
	List<Participant> findInRoom(UUID meetingId);

	/** Participants still reconnecting who lost the connection before the given time. */
	List<Participant> findDisconnectedBefore(Instant limit);

}
