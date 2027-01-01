package com.meetflow.participant.infra;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantRepository;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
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

	@Override
	@Query("""
			select p from Participant p
			where p.meetingId = :meetingId
			and (p.joinedAt is not null or p.status = ParticipantStatus.REJECTED)
			order by p.joinedAt nulls last, p.requestedAt""")
	List<Participant> findAttendance(UUID meetingId);

	@Override
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select p from Participant p
			where p.meetingId = :meetingId
			and p.status in (ParticipantStatus.CONNECTED, ParticipantStatus.RECONNECTING)""")
	List<Participant> findInRoom(UUID meetingId);

	@Override
	@Query("""
			select p from Participant p
			where p.status = ParticipantStatus.RECONNECTING and p.disconnectedAt < :limit""")
	List<Participant> findDisconnectedBefore(Instant limit);

}
