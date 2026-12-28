package com.meetflow.auth.infra;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import com.meetflow.auth.application.AccessToken;
import com.meetflow.auth.application.Caller;
import com.meetflow.auth.application.TokenIssuer;
import com.meetflow.auth.domain.User;
import com.meetflow.shared.config.MeetFlowProperties;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
class JwtTokenIssuer implements TokenIssuer {

	private final JwtEncoder encoder;
	private final MeetFlowProperties properties;

	JwtTokenIssuer(JwtEncoder encoder, MeetFlowProperties properties) {
		this.encoder = encoder;
		this.properties = properties;
	}

	@Override
	public AccessToken issueFor(User user) {
		return issue(user.getId(), Caller.USER_SCOPE);
	}

	@Override
	public AccessToken issueForGuest(UUID participantId) {
		return issue(participantId, Caller.GUEST_SCOPE);
	}

	private AccessToken issue(UUID subject, String scope) {
		// JWT dates have second precision
		Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		Instant expiresAt = now.plus(properties.jwtTtl());
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(subject.toString())
			.issuedAt(now)
			.expiresAt(expiresAt)
			.claim("scope", scope)
			.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new AccessToken(value, expiresAt);
	}

}
