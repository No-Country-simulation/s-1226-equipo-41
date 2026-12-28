package com.meetflow.meeting.api;

import java.util.Map;

import com.meetflow.meeting.domain.InvalidMeetingStateException;
import com.meetflow.meeting.domain.MeetingNotFoundException;
import com.meetflow.meeting.domain.NotMeetingHostException;
import com.meetflow.meeting.domain.ScheduledInThePastException;
import com.meetflow.shared.api.Problems;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class MeetingExceptionHandler {

	@ExceptionHandler
	ProblemDetail handle(MeetingNotFoundException ex) {
		return Problems.of(HttpStatus.NOT_FOUND, "MEETING_NOT_FOUND", ex.getMessage());
	}

	@ExceptionHandler
	ProblemDetail handle(NotMeetingHostException ex) {
		return Problems.of(HttpStatus.FORBIDDEN, "NOT_MEETING_HOST", ex.getMessage());
	}

	@ExceptionHandler
	ProblemDetail handle(InvalidMeetingStateException ex) {
		return Problems.of(HttpStatus.CONFLICT, "INVALID_MEETING_STATE", ex.getMessage());
	}

	@ExceptionHandler
	ProblemDetail handle(ScheduledInThePastException ex) {
		return Problems.validation(Map.of("scheduledAt", ex.getMessage()));
	}

}
