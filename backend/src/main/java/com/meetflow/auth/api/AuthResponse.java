package com.meetflow.auth.api;

import java.time.Instant;

import com.meetflow.auth.application.AuthSession;

record AuthResponse(String accessToken, Instant expiresAt, UserResponse user) {

	static AuthResponse from(AuthSession session) {
		return new AuthResponse(session.token().value(), session.token().expiresAt(),
				UserResponse.from(session.user()));
	}

}
