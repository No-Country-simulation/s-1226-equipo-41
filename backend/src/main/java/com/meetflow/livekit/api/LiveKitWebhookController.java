package com.meetflow.livekit.api;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.meetflow.livekit.domain.ParticipantJoinedRoom;
import com.meetflow.livekit.domain.ParticipantLeftRoom;
import com.meetflow.livekit.domain.RoomFinished;
import io.livekit.server.WebhookReceiver;
import livekit.LivekitModels.DisconnectReason;
import livekit.LivekitModels.ParticipantInfo;
import livekit.LivekitWebhook.WebhookEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Turns LiveKit webhooks into events that do not depend on its SDK. */
@RestController
class LiveKitWebhookController {

	private static final Logger log = LoggerFactory.getLogger(LiveKitWebhookController.class);

	private final WebhookReceiver receiver;
	private final ApplicationEventPublisher events;

	LiveKitWebhookController(WebhookReceiver receiver, ApplicationEventPublisher events) {
		this.receiver = receiver;
		this.events = events;
	}

	/** @param body raw bytes, because the signature covers the exact content */
	@PostMapping("/api/livekit/webhook")
	ResponseEntity<Void> receive(@RequestBody byte[] body,
			@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String signature) {
		WebhookEvent event;
		try {
			event = receiver.receive(new String(body, StandardCharsets.UTF_8), signature);
		}
		catch (Exception ex) { // Kotlin code: it also throws checked exceptions without declaring them
			log.warn("Rejected a LiveKit webhook: {}", ex.toString());
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}
		try {
			translate(event).ifPresent(events::publishEvent);
			return ResponseEntity.ok().build();
		}
		catch (OptimisticLockingFailureException ex) {
			// Someone changed the meeting at the same time. LiveKit sends the webhook again on a 5xx
			return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
		}
	}

	private static Optional<Object> translate(WebhookEvent event) {
		try {
			return Optional.ofNullable(toDomainEvent(event));
		}
		catch (IllegalArgumentException ex) {
			// The names are not ids, so MeetFlow did not create this room: it only shares the LiveKit project
			return Optional.empty();
		}
	}

	private static Object toDomainEvent(WebhookEvent event) {
		Instant at = Instant.ofEpochSecond(event.getCreatedAt());
		String room = event.getRoom().getName();
		ParticipantInfo participant = event.getParticipant();
		return switch (event.getEvent()) {
			case "participant_joined" -> new ParticipantJoinedRoom(UUID.fromString(room),
					UUID.fromString(participant.getIdentity()), participant.getSid(), at);
			case "participant_left" -> new ParticipantLeftRoom(UUID.fromString(room),
					UUID.fromString(participant.getIdentity()), participant.getSid(),
					lostConnection(participant.getDisconnectReason()), at);
			case "room_finished" -> new RoomFinished(UUID.fromString(room), at);
			default -> null;
		};
	}

	/** Anything that is not clearly a decision counts as a lost connection, so the participant can come back. */
	private static boolean lostConnection(DisconnectReason reason) {
		return switch (reason) {
			case CLIENT_INITIATED, PARTICIPANT_REMOVED, ROOM_DELETED, ROOM_CLOSED -> false;
			default -> true;
		};
	}

}
