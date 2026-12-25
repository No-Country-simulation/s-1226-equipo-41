package com.meetflow.participant.domain;

public class ParticipantNotFoundException extends RuntimeException {

	public ParticipantNotFoundException() {
		super("The participant does not exist in this meeting");
	}

}
