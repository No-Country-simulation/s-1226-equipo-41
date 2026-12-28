package com.meetflow.lobby.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.meetflow.auth.application.AuthService;
import com.meetflow.auth.application.Caller;
import com.meetflow.auth.application.TokenIssuer;
import com.meetflow.auth.domain.InvalidCredentialsException;
import com.meetflow.auth.domain.User;
import com.meetflow.lobby.domain.GuestNameRequiredException;
import com.meetflow.meeting.application.MeetingService;
import com.meetflow.meeting.domain.Meeting;
import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantNotFoundException;
import com.meetflow.participant.domain.ParticipantRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LobbyService {

	private final MeetingService meetingService;
	private final AuthService authService;
	private final TokenIssuer tokenIssuer;
	private final ParticipantRepository participants;

	public LobbyService(MeetingService meetingService, AuthService authService, TokenIssuer tokenIssuer,
			ParticipantRepository participants) {
		this.meetingService = meetingService;
		this.authService = authService;
		this.tokenIssuer = tokenIssuer;
		this.participants = participants;
	}

	/**
	 * Asks to join a meeting. Whoever already has an active place gets the same one back, so reloading the page
	 * does not create another request.
	 *
	 * @param guestName ignored for accounts, which join with their own name
	 */
	public JoinResult join(UUID meetingId, Caller caller, String guestName) {
		Meeting meeting = meetingService.find(meetingId);
		meeting.requireOpenRoom();
		return switch (caller) {
			case Caller.Account(UUID userId) -> new JoinResult(joinWithAccount(meeting, userId), null);
			case Caller.Guest(UUID participantId) -> asGuest(participants.findById(participantId)
				.filter(participant -> participant.belongsTo(meetingId) && participant.isActive())
				.orElseGet(() -> newGuest(meetingId, guestName)));
			case Caller.Anonymous() -> asGuest(newGuest(meetingId, guestName));
		};
	}

	@Transactional(readOnly = true)
	public List<Participant> findRequests(UUID meetingId, UUID hostId) {
		meetingService.findHosted(meetingId, hostId);
		return participants.findRequested(meetingId);
	}

	@Transactional
	public Participant approve(UUID meetingId, UUID participantId, UUID hostId) {
		return decide(meetingId, participantId, hostId, Participant::approve);
	}

	@Transactional
	public Participant reject(UUID meetingId, UUID participantId, UUID hostId) {
		return decide(meetingId, participantId, hostId, Participant::reject);
	}

	private Participant decide(UUID meetingId, UUID participantId, UUID hostId, Consumer<Participant> decision) {
		meetingService.findHosted(meetingId, hostId).requireOpenRoom();
		Participant participant = participants.findById(participantId)
			.filter(found -> found.belongsTo(meetingId))
			.orElseThrow(ParticipantNotFoundException::new);
		decision.accept(participant);
		return participant;
	}

	private Participant joinWithAccount(Meeting meeting, UUID userId) {
		return participants.findActive(meeting.getId(), userId).orElseGet(() -> newWithAccount(meeting, userId));
	}

	// Not transactional on purpose: save() must commit here for the unique index to be caught below
	private Participant newWithAccount(Meeting meeting, UUID userId) {
		User user = authService.findUser(userId).orElseThrow(InvalidCredentialsException::new);
		Participant participant = meeting.isHostedBy(userId)
				? Participant.host(meeting.getId(), userId, user.getName(), Instant.now())
				: Participant.withAccount(meeting.getId(), userId, user.getName(), Instant.now());
		try {
			return participants.save(participant);
		}
		catch (DataIntegrityViolationException ex) {
			// Two simultaneous requests from the same account: both get the one that was saved
			return participants.findActive(meeting.getId(), userId).orElseThrow(() -> ex);
		}
	}

	private Participant newGuest(UUID meetingId, String name) {
		if (name == null || name.isBlank()) {
			throw new GuestNameRequiredException();
		}
		return participants.save(Participant.guest(meetingId, name, Instant.now()));
	}

	private JoinResult asGuest(Participant participant) {
		return new JoinResult(participant, tokenIssuer.issueForGuest(participant.getId()));
	}

}
