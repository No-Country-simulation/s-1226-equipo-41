package com.meetflow.participant.domain;

public class InvalidParticipantStateException extends RuntimeException {

	public InvalidParticipantStateException(ParticipantStatus status, String action) {
		super("A participant in state %s cannot be %s".formatted(status, action));
	}

}
