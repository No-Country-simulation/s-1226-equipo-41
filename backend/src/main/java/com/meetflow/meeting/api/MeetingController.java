package com.meetflow.meeting.api;

import java.util.List;
import java.util.UUID;

import com.meetflow.meeting.application.MeetingService;
import com.meetflow.meeting.domain.Meeting;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meetings")
class MeetingController {

	private final MeetingService meetingService;

	MeetingController(MeetingService meetingService) {
		this.meetingService = meetingService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	MeetingResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateMeetingRequest request) {
		return MeetingResponse.from(meetingService.create(userId(jwt), request.title(), request.scheduledAt()));
	}

	@GetMapping("/upcoming")
	List<MeetingResponse> upcoming(@AuthenticationPrincipal Jwt jwt) {
		return meetingService.findUpcoming(userId(jwt)).stream().map(MeetingResponse::from).toList();
	}

	/** Public: {@code jwt} is null for someone who has not logged in. */
	@GetMapping("/by-code/{code}")
	MeetingPreviewResponse byCode(@AuthenticationPrincipal Jwt jwt, @PathVariable String code) {
		Meeting meeting = meetingService.findByCode(code);
		return MeetingPreviewResponse.from(meeting, jwt != null && meeting.isHostedBy(userId(jwt)));
	}

	@PutMapping("/{id}")
	MeetingResponse edit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody EditMeetingRequest request) {
		return MeetingResponse.from(meetingService.edit(id, userId(jwt), request.title(), request.scheduledAt()));
	}

	@PostMapping("/{id}/open")
	MeetingResponse open(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return MeetingResponse.from(meetingService.open(id, userId(jwt)));
	}

	@PostMapping("/{id}/end")
	MeetingResponse end(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return MeetingResponse.from(meetingService.end(id, userId(jwt)));
	}

	@PostMapping("/{id}/cancel")
	MeetingResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return MeetingResponse.from(meetingService.cancel(id, userId(jwt)));
	}

	private static UUID userId(Jwt jwt) {
		return UUID.fromString(jwt.getSubject());
	}

}
