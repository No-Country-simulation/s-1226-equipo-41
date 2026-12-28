package com.meetflow.auth.infra;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.meetflow.auth.application.AccessToken;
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

	/** Separates account tokens from the guest tokens described in ADR 004. */
	static final String USER_SCOPE = "user";

	private final JwtEncoder encoder;
	private final MeetFlowProperties properties;

	JwtTokenIssuer(JwtEncoder encoder, MeetFlowProperties properties) {
		this.encoder = encoder;
		this.properties = properties;
	}

	@Override
	public AccessToken issueFor(User user) {
		// JWT dates have second precision
		Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		Instant expiresAt = now.plus(properties.jwtTtl());
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(user.getId().toString())
			.issuedAt(now)
			.expiresAt(expiresAt)
			.claim("scope", USER_SCOPE)
			.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new AccessToken(value, expiresAt);
	}

}
