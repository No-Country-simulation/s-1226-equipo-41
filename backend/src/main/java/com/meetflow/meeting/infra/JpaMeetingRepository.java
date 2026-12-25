package com.meetflow.meeting.infra;

import java.util.List;
import java.util.UUID;

import com.meetflow.meeting.domain.Meeting;
import com.meetflow.meeting.domain.MeetingRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface JpaMeetingRepository extends Repository<Meeting, UUID>, MeetingRepository {

	@Override
	@Query("""
			select m from Meeting m
			where m.hostId = :hostId and m.status not in (MeetingStatus.ENDED, MeetingStatus.CANCELLED)
			order by coalesce(m.scheduledAt, m.createdAt)""")
	List<Meeting> findPendingByHost(UUID hostId);

}
