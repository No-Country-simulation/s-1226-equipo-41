package com.meetflow.participant.domain;

/** Transitions are described in docs/states.md. The ones that depend on LiveKit are not implemented yet. */
public enum ParticipantStatus {

	REQUESTED, APPROVED, REJECTED, CONNECTED, RECONNECTING, LEFT

}
