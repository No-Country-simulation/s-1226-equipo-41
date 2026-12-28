package com.meetflow.lobby.application;

import com.meetflow.auth.application.AccessToken;
import com.meetflow.participant.domain.Participant;

/** @param guestToken null for accounts, which keep using their own token */
public record JoinResult(Participant participant, AccessToken guestToken) {
}
