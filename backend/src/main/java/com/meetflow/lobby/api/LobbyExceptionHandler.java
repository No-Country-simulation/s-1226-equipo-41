package com.meetflow.lobby.api;

import java.util.Map;

import com.meetflow.lobby.domain.GuestNameRequiredException;
import com.meetflow.shared.api.Problems;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class LobbyExceptionHandler {

	@ExceptionHandler
	ProblemDetail handle(GuestNameRequiredException ex) {
		return Problems.validation(Map.of("name", ex.getMessage()));
	}

}
