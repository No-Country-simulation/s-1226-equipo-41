package com.meetflow.auth.application;

import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;

/** Who makes a request. Accounts and guests carry different tokens (ADR 004). */
public sealed interface Caller {

	String USER_SCOPE = "user";

	String GUEST_SCOPE = "guest";

	record Account(UUID userId) implements Caller {
	}

	/** A guest exists only as a participant, so the token is limited to that participant's meeting. */
	record Guest(UUID participantId) implements Caller {
	}

	record Anonymous() implements Caller {
	}

	/** @param jwt null when the request has no token */
	static Caller from(Jwt jwt) {
		String scope = (jwt != null) ? jwt.getClaimAsString("scope") : "";
		return switch (scope) {
			case USER_SCOPE -> new Account(UUID.fromString(jwt.getSubject()));
			case GUEST_SCOPE -> new Guest(UUID.fromString(jwt.getSubject()));
			case null, default -> new Anonymous();
		};
	}

}
