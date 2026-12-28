package com.meetflow.participant.api;

import com.meetflow.participant.domain.InvalidParticipantStateException;
import com.meetflow.participant.domain.ParticipantNotFoundException;
import com.meetflow.shared.api.Problems;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ParticipantExceptionHandler {

	@ExceptionHandler
	ProblemDetail handle(ParticipantNotFoundException ex) {
		return Problems.of(HttpStatus.NOT_FOUND, "PARTICIPANT_NOT_FOUND", ex.getMessage());
	}

	@ExceptionHandler
	ProblemDetail handle(InvalidParticipantStateException ex) {
		return Problems.of(HttpStatus.CONFLICT, "INVALID_PARTICIPANT_STATE", ex.getMessage());
	}

}
