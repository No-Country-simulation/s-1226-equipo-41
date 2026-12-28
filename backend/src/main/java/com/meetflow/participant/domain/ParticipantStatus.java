package com.meetflow.participant.domain;

/** Transitions are described in docs/states.md. */
public enum ParticipantStatus {

	REQUESTED, APPROVED, REJECTED, CONNECTED, RECONNECTING, LEFT

}
