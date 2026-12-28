package com.meetflow.meeting.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.meetflow.meeting.domain.Meeting;
import com.meetflow.meeting.domain.MeetingClosed;
import com.meetflow.meeting.domain.MeetingCode;
import com.meetflow.meeting.domain.MeetingNotFoundException;
import com.meetflow.meeting.domain.MeetingRepository;
import com.meetflow.meeting.domain.MeetingStatus;
import com.meetflow.meeting.domain.NotMeetingHostException;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MeetingService {

	private final MeetingRepository meetings;
	private final ApplicationEventPublisher events;

	public MeetingService(MeetingRepository meetings, ApplicationEventPublisher events) {
		this.meetings = meetings;
		this.events = events;
	}

	public Meeting create(UUID hostId, String title, Instant scheduledAt) {
		return meetings.save(new Meeting(unusedCode(), hostId, title, scheduledAt, Instant.now()));
	}

	@Transactional(readOnly = true)
	public List<Meeting> findUpcoming(UUID hostId) {
		return meetings.findPendingByHost(hostId);
	}

	@Transactional(readOnly = true)
	public Meeting findByCode(String code) {
		return meetings.findByCode(MeetingCode.normalize(code)).orElseThrow(MeetingNotFoundException::new);
	}

	@Transactional(readOnly = true)
	public Meeting find(UUID meetingId) {
		return meetings.findById(meetingId).orElseThrow(MeetingNotFoundException::new);
	}

	/** Finds a meeting that only its host can manage. */
	@Transactional(readOnly = true)
	public Meeting findHosted(UUID meetingId, UUID userId) {
		Meeting meeting = find(meetingId);
		if (!meeting.isHostedBy(userId)) {
			throw new NotMeetingHostException();
		}
		return meeting;
	}

	public Meeting edit(UUID meetingId, UUID userId, String title, Instant scheduledAt) {
		return asHost(meetingId, userId, meeting -> meeting.edit(title, scheduledAt, Instant.now()));
	}

	public Meeting open(UUID meetingId, UUID userId) {
		return asHost(meetingId, userId, Meeting::open);
	}

	public Meeting end(UUID meetingId, UUID userId) {
		Instant now = Instant.now();
		Meeting meeting = asHost(meetingId, userId, found -> found.end(now));
		events.publishEvent(new MeetingClosed(meetingId, now));
		return meeting;
	}

	public Meeting cancel(UUID meetingId, UUID userId) {
		Meeting meeting = asHost(meetingId, userId, Meeting::cancel);
		events.publishEvent(new MeetingClosed(meetingId, Instant.now()));
		return meeting;
	}

	/** The host entered the room. Does nothing if the meeting was already live. */
	public void start(UUID meetingId, Instant at) {
		Meeting meeting = find(meetingId);
		if (meeting.getStatus() == MeetingStatus.WAITING) {
			meeting.start(at);
		}
	}

	/** Everybody left a live meeting without the host ending it. */
	public void endAbandoned(UUID meetingId, Instant at) {
		meetings.findById(meetingId).filter(meeting -> meeting.getStatus() == MeetingStatus.LIVE).ifPresent(meeting -> {
			meeting.end(at);
			events.publishEvent(new MeetingClosed(meetingId, at));
		});
	}

	private Meeting asHost(UUID meetingId, UUID userId, Consumer<Meeting> action) {
		Meeting meeting = findHosted(meetingId, userId);
		action.accept(meeting);
		return meeting;
	}

	private String unusedCode() {
		String code;
		do {
			code = MeetingCode.random();
		}
		while (meetings.existsByCode(code));
		return code;
	}

}
