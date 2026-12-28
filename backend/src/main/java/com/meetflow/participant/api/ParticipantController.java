package com.meetflow.participant.api;

import java.util.UUID;

import com.meetflow.auth.application.Caller;
import com.meetflow.participant.application.ParticipantService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meetings/{meetingId}/participants")
class ParticipantController {

	private final ParticipantService participantService;

	ParticipantController(ParticipantService participantService) {
		this.participantService = participantService;
	}

	@GetMapping("/me")
	ParticipantResponse me(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID meetingId) {
		return ParticipantResponse.from(participantService.findOwn(meetingId, Caller.from(jwt)));
	}

	@PostMapping("/me/media-token")
	MediaTokenResponse mediaToken(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID meetingId) {
		return MediaTokenResponse.from(participantService.issueMediaAccess(meetingId, Caller.from(jwt)));
	}

}
