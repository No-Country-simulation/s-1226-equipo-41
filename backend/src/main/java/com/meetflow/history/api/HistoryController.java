package com.meetflow.history.api;

import java.util.List;
import java.util.UUID;

import com.meetflow.history.application.HistoryService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meetings/history")
class HistoryController {

	private final HistoryService historyService;

	HistoryController(HistoryService historyService) {
		this.historyService = historyService;
	}

	@GetMapping
	List<PastMeetingResponse> list(@AuthenticationPrincipal Jwt jwt) {
		UUID userId = userId(jwt);
		return historyService.findAll(userId).stream().map(past -> PastMeetingResponse.from(past, userId)).toList();
	}

	@GetMapping("/{meetingId}")
	PastMeetingDetailResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID meetingId) {
		return PastMeetingDetailResponse.from(historyService.find(meetingId, userId(jwt)));
	}

	private static UUID userId(Jwt jwt) {
		return UUID.fromString(jwt.getSubject());
	}

}
