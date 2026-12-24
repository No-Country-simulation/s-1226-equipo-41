package com.meetflow.auth.domain;

public class EmailAlreadyRegisteredException extends RuntimeException {

	public EmailAlreadyRegisteredException() {
		super("The email is already registered");
	}

}
