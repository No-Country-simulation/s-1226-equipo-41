package com.meetflow.lobby.domain;

public class GuestNameRequiredException extends RuntimeException {

	public GuestNameRequiredException() {
		super("must not be blank");
	}

}
