package com.meetflow.auth.api;

import com.meetflow.auth.domain.EmailAlreadyRegisteredException;
import com.meetflow.auth.domain.InvalidCredentialsException;
import com.meetflow.shared.api.Problems;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class AuthExceptionHandler {

	@ExceptionHandler
	ProblemDetail handle(EmailAlreadyRegisteredException ex) {
		return Problems.of(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", ex.getMessage());
	}

	@ExceptionHandler
	ProblemDetail handle(InvalidCredentialsException ex) {
		return Problems.of(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ex.getMessage());
	}

}
