package com.meetflow.meeting.domain;

public class MeetingNotFoundException extends RuntimeException {

	public MeetingNotFoundException() {
		super("The meeting does not exist");
	}

}
