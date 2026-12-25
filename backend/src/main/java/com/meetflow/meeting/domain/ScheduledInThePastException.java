package com.meetflow.meeting.domain;

public class ScheduledInThePastException extends RuntimeException {

	public ScheduledInThePastException() {
		super("must be a future date");
	}

}
