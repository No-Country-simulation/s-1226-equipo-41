package com.meetflow.history.infra;

import java.util.List;
import java.util.UUID;

import com.meetflow.history.domain.HistoryRepository;
import com.meetflow.history.domain.PastMeeting;
import com.meetflow.meeting.domain.Meeting;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface JpaHistoryRepository extends Repository<Meeting, UUID>, HistoryRepository {

	@Override
	@Query("""
			select new com.meetflow.history.domain.PastMeeting(m, (
				select count(distinct coalesce(p.userId, p.id)) from Participant p
				where p.meetingId = m.id and p.joinedAt is not null))
			from Meeting m
			where m.status = MeetingStatus.ENDED and (m.hostId = :userId or exists (
				select 1 from Participant own
				where own.meetingId = m.id and own.userId = :userId and own.joinedAt is not null))
			order by m.startedAt desc""")
	List<PastMeeting> findByAccount(UUID userId);

}
