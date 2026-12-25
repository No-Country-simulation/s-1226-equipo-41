package com.meetflow.meeting.domain;

public class NotMeetingHostException extends RuntimeException {

	public NotMeetingHostException() {
		super("Only the host can manage the meeting");
	}

}
