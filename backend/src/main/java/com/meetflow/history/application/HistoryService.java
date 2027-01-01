package com.meetflow.history.application;

import java.util.List;
import java.util.UUID;

import com.meetflow.history.domain.HistoryRepository;
import com.meetflow.history.domain.PastMeeting;
import com.meetflow.meeting.application.MeetingService;
import com.meetflow.meeting.domain.Meeting;
import com.meetflow.meeting.domain.MeetingNotFoundException;
import com.meetflow.meeting.domain.MeetingStatus;
import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HistoryService {

	private final HistoryRepository history;
	private final MeetingService meetingService;
	private final ParticipantRepository participants;

	public HistoryService(HistoryRepository history, MeetingService meetingService,
			ParticipantRepository participants) {
		this.history = history;
		this.meetingService = meetingService;
		this.participants = participants;
	}

	public List<PastMeeting> findAll(UUID userId) {
		return history.findByAccount(userId);
	}

	/** A meeting that is not in the account's history is reported as missing, so nobody learns that it exists. */
	public PastMeetingDetail find(UUID meetingId, UUID userId) {
		Meeting meeting = meetingService.find(meetingId);
		List<Participant> attendance = participants.findAttendance(meetingId);
		boolean tookPart = meeting.isHostedBy(userId)
				|| attendance.stream().anyMatch(participant -> participant.isAccount(userId) && participant.wasInRoom());
		if (meeting.getStatus() != MeetingStatus.ENDED || !tookPart) {
			throw new MeetingNotFoundException();
		}
		return new PastMeetingDetail(meeting, attendance);
	}

}
