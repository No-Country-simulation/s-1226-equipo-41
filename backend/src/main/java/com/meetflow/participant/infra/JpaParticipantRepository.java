package com.meetflow.participant.infra;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface JpaParticipantRepository extends Repository<Participant, UUID>, ParticipantRepository {

	@Override
	@Query("""
			select p from Participant p
			where p.meetingId = :meetingId and p.userId = :userId
			and p.status not in (ParticipantStatus.REJECTED, ParticipantStatus.LEFT)""")
	Optional<Participant> findActive(UUID meetingId, UUID userId);

	@Override
	@Query("""
			select p from Participant p
			where p.meetingId = :meetingId and p.userId = :userId
			order by p.requestedAt desc limit 1""")
	Optional<Participant> findLatest(UUID meetingId, UUID userId);

	@Override
	@Query("""
			select p from Participant p
			where p.meetingId = :meetingId and p.status = ParticipantStatus.REQUESTED
			order by p.requestedAt""")
	List<Participant> findRequested(UUID meetingId);

}
