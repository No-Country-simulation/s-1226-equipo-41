package com.meetflow.participant.application;

import java.util.Optional;
import java.util.UUID;

import com.meetflow.auth.application.Caller;
import com.meetflow.livekit.domain.MediaAccess;
import com.meetflow.livekit.domain.MediaServerGateway;
import com.meetflow.meeting.application.MeetingService;
import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantNotFoundException;
import com.meetflow.participant.domain.ParticipantRepository;

import org.springframework.stereotype.Service;

@Service
public class ParticipantService {

	private final ParticipantRepository participants;
	private final MeetingService meetingService;
	private final MediaServerGateway mediaServer;

	public ParticipantService(ParticipantRepository participants, MeetingService meetingService,
			MediaServerGateway mediaServer) {
		this.participants = participants;
		this.meetingService = meetingService;
		this.mediaServer = mediaServer;
	}

	/** Finds the caller's own place in a meeting. */
	public Participant findOwn(UUID meetingId, Caller caller) {
		Optional<Participant> own = switch (caller) {
			case Caller.Account(UUID userId) -> participants.findLatest(meetingId, userId);
			case Caller.Guest(UUID participantId) ->
				participants.findById(participantId).filter(participant -> participant.belongsTo(meetingId));
			case Caller.Anonymous() -> Optional.empty();
		};
		return own.orElseThrow(ParticipantNotFoundException::new);
	}

	/** Lets the caller connect to the media room, the first time or after losing the connection. */
	public MediaAccess issueMediaAccess(UUID meetingId, Caller caller) {
		meetingService.find(meetingId).requireOpenRoom();
		Participant participant = findOwn(meetingId, caller);
		participant.requireAdmitted();
		return mediaServer.issueAccess(meetingId, participant.getId(), participant.getDisplayName(),
				participant.getRole().name());
	}

}
