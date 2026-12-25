package com.meetflow.participant.application;

import java.util.Optional;
import java.util.UUID;

import com.meetflow.auth.application.Caller;
import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantNotFoundException;
import com.meetflow.participant.domain.ParticipantRepository;

import org.springframework.stereotype.Service;

@Service
public class ParticipantService {

	private final ParticipantRepository participants;

	public ParticipantService(ParticipantRepository participants) {
		this.participants = participants;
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

}
