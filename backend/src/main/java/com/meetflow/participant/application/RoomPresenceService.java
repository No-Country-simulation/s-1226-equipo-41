package com.meetflow.participant.application;

import java.time.Instant;

import com.meetflow.livekit.domain.MediaServerGateway;
import com.meetflow.livekit.domain.ParticipantJoinedRoom;
import com.meetflow.livekit.domain.ParticipantLeftRoom;
import com.meetflow.livekit.domain.RoomFinished;
import com.meetflow.meeting.application.MeetingService;
import com.meetflow.meeting.domain.Meeting;
import com.meetflow.meeting.domain.MeetingClosed;
import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantRepository;
import com.meetflow.participant.domain.ParticipantRole;
import com.meetflow.shared.config.MeetFlowProperties;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the state of participants and meetings in line with what happens in the media room. */
@Service
@Transactional
public class RoomPresenceService {

	private final ParticipantRepository participants;
	private final MeetingService meetingService;
	private final MediaServerGateway mediaServer;
	private final MeetFlowProperties properties;

	public RoomPresenceService(ParticipantRepository participants, MeetingService meetingService,
			MediaServerGateway mediaServer, MeetFlowProperties properties) {
		this.participants = participants;
		this.meetingService = meetingService;
		this.mediaServer = mediaServer;
		this.properties = properties;
	}

	// Unknown participants are ignored: they can belong to another environment that shares the LiveKit project

	@EventListener
	public void on(ParticipantJoinedRoom event) {
		participants.findById(event.participantId())
			.filter(participant -> participant.belongsTo(event.meetingId()))
			.filter(participant -> !participant.hasMediaSession(event.sessionId()))
			.ifPresent(participant -> enter(participant, event));
	}

	@EventListener
	public void on(ParticipantLeftRoom event) {
		participants.findById(event.participantId())
			.filter(participant -> participant.belongsTo(event.meetingId()))
			.ifPresent(participant -> participant.disconnect(event.sessionId(), event.lostConnection(), event.at()));
	}

	@EventListener
	public void on(RoomFinished event) {
		meetingService.endAbandoned(event.meetingId(), event.at());
	}

	@EventListener
	public void on(MeetingClosed event) {
		participants.findInRoom(event.meetingId()).forEach(participant -> participant.leave(event.at()));
	}

	/** Gives up on the participants who did not come back in time. */
	public void expireReconnections() {
		Instant limit = Instant.now().minus(properties.reconnectGrace());
		participants.findDisconnectedBefore(limit).forEach(participant -> participant.leave(limit));
	}

	private void enter(Participant participant, ParticipantJoinedRoom event) {
		Meeting meeting = meetingService.find(event.meetingId());
		if (!meeting.isRoomOpen() || !participant.isAdmitted()) {
			// A LiveKit token can outlive the permission it was issued for
			mediaServer.removeParticipant(event.meetingId(), event.participantId());
			return;
		}
		participant.connect(event.sessionId(), event.at());
		if (participant.getRole() == ParticipantRole.HOST) {
			meetingService.start(event.meetingId(), event.at());
		}
	}

}
