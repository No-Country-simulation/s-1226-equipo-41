package com.meetflow.meeting.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingRepository {

	Meeting save(Meeting meeting);

	Optional<Meeting> findById(UUID id);

	Optional<Meeting> findByCode(String code);

	boolean existsByCode(String code);

	/** Meetings of a host that are neither ended nor cancelled, soonest first. */
	List<Meeting> findPendingByHost(UUID hostId);

}
