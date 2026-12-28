package com.meetflow.participant.domain;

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

}
