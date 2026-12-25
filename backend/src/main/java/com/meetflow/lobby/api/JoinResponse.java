package com.meetflow.lobby.api;

import java.time.Instant;

import com.meetflow.lobby.application.JoinResult;
import com.meetflow.participant.api.ParticipantResponse;

/** @param guestToken null for accounts, which keep using their own token */
record JoinResponse(ParticipantResponse participant, GuestToken guestToken) {

	record GuestToken(String accessToken, Instant expiresAt) {
	}

	static JoinResponse from(JoinResult result) {
		GuestToken guestToken = (result.guestToken() != null)
				? new GuestToken(result.guestToken().value(), result.guestToken().expiresAt()) : null;
		return new JoinResponse(ParticipantResponse.from(result.participant()), guestToken);
	}

}
