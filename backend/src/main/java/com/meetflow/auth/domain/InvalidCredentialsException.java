package com.meetflow.auth.domain;

public class InvalidCredentialsException extends RuntimeException {

	public InvalidCredentialsException() {
		super("Wrong email or password");
	}

}
