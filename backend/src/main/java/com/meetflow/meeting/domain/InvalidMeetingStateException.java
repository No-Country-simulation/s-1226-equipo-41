package com.meetflow.meeting.domain;

public class InvalidMeetingStateException extends RuntimeException {

	public InvalidMeetingStateException(MeetingStatus status, String action) {
		super("A meeting in state %s cannot be %s".formatted(status, action));
	}

}
