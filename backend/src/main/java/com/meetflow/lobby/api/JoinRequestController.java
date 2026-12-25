package com.meetflow.lobby.api;

import java.util.List;
import java.util.UUID;

import com.meetflow.auth.application.Caller;
import com.meetflow.lobby.application.LobbyService;
import com.meetflow.participant.api.ParticipantResponse;
import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meetings/{meetingId}/join-requests")
class JoinRequestController {

	private final LobbyService lobbyService;

	JoinRequestController(LobbyService lobbyService) {
		this.lobbyService = lobbyService;
	}

	/** Public: {@code jwt} is null for a guest who has not asked to join yet. */
	@PostMapping
	JoinResponse join(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID meetingId,
			@Valid @RequestBody(required = false) JoinRequest request) {
		String guestName = (request != null) ? request.name() : null;
		return JoinResponse.from(lobbyService.join(meetingId, Caller.from(jwt), guestName));
	}

	@GetMapping
	List<ParticipantResponse> pending(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID meetingId) {
		return lobbyService.findRequests(meetingId, userId(jwt)).stream().map(ParticipantResponse::from).toList();
	}

	@PostMapping("/{participantId}/approve")
	ParticipantResponse approve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID meetingId,
			@PathVariable UUID participantId) {
		return ParticipantResponse.from(lobbyService.approve(meetingId, participantId, userId(jwt)));
	}

	@PostMapping("/{participantId}/reject")
	ParticipantResponse reject(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID meetingId,
			@PathVariable UUID participantId) {
		return ParticipantResponse.from(lobbyService.reject(meetingId, participantId, userId(jwt)));
	}

	private static UUID userId(Jwt jwt) {
		return UUID.fromString(jwt.getSubject());
	}

}
