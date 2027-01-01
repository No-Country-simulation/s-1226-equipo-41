package com.meetflow.participant.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Someone's place in one meeting. Its id is also the identity in guest tokens and in LiveKit. */
@Entity
@Table(name = "participants")
public class Participant {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, updatable = false)
	private UUID meetingId;

	/** Null for guests. */
	@Column(updatable = false)
	private UUID userId;

	/** Copied when asking to join, so later changes to the account do not alter past meetings. */
	@Column(nullable = false, updatable = false)
	private String displayName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private ParticipantRole role;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ParticipantStatus status;

	@Column(nullable = false, updatable = false)
	private Instant requestedAt;

	/** First time in the room; reconnecting does not change it. */
	private Instant joinedAt;

	private Instant leftAt;

	private Instant disconnectedAt;

	private String mediaSessionId;

	/** Stops an approval and a rejection made at the same time from both succeeding. */
	@Version
	private Long version;

	protected Participant() {
	}

	private Participant(UUID meetingId, UUID userId, String displayName, ParticipantRole role, ParticipantStatus status,
			Instant now) {
		this.meetingId = meetingId;
		this.userId = userId;
		this.displayName = displayName.strip();
		this.role = role;
		this.status = status;
		this.requestedAt = now;
	}

	/** The host skips the waiting room. */
	public static Participant host(UUID meetingId, UUID userId, String displayName, Instant now) {
		return new Participant(meetingId, userId, displayName, ParticipantRole.HOST, ParticipantStatus.APPROVED, now);
	}

	public static Participant withAccount(UUID meetingId, UUID userId, String displayName, Instant now) {
		return new Participant(meetingId, userId, displayName, ParticipantRole.PARTICIPANT, ParticipantStatus.REQUESTED,
				now);
	}

	public static Participant guest(UUID meetingId, String displayName, Instant now) {
		return new Participant(meetingId, null, displayName, ParticipantRole.PARTICIPANT, ParticipantStatus.REQUESTED,
				now);
	}

	public void approve() {
		requireRequested("approved");
		this.status = ParticipantStatus.APPROVED;
	}

	public void reject() {
		requireRequested("rejected");
		this.status = ParticipantStatus.REJECTED;
	}

	public void connect(String sessionId, Instant at) {
		requireAdmitted();
		this.status = ParticipantStatus.CONNECTED;
		this.mediaSessionId = sessionId;
		this.disconnectedAt = null;
		if (joinedAt == null) {
			this.joinedAt = at;
		}
	}

	/** Ignores sessions already replaced by a newer one, for example after opening the meeting in another tab. */
	public void disconnect(String sessionId, boolean lostConnection, Instant at) {
		if (status != ParticipantStatus.CONNECTED || !hasMediaSession(sessionId)) {
			return;
		}
		if (lostConnection) {
			this.status = ParticipantStatus.RECONNECTING;
			this.disconnectedAt = at;
		}
		else {
			leave(at);
		}
	}

	/** Someone who was reconnecting left when the connection was lost, not when the wait was over. */
	public void leave(Instant at) {
		if (status != ParticipantStatus.CONNECTED && status != ParticipantStatus.RECONNECTING) {
			throw new InvalidParticipantStateException(status, "taken out of the room");
		}
		this.leftAt = (disconnectedAt != null) ? disconnectedAt : at;
		this.disconnectedAt = null;
		this.status = ParticipantStatus.LEFT;
	}

	public void requireAdmitted() {
		if (!isAdmitted()) {
			throw new InvalidParticipantStateException(status, "connected");
		}
	}

	/** Whether the participant can be in the room. */
	public boolean isAdmitted() {
		return isActive() && status != ParticipantStatus.REQUESTED;
	}

	public boolean hasMediaSession(String sessionId) {
		return sessionId.equals(mediaSessionId);
	}

	public boolean belongsTo(UUID meetingId) {
		return this.meetingId.equals(meetingId);
	}

	/** Whether this place is still in use; otherwise the person has to ask to join again. */
	public boolean isActive() {
		return status != ParticipantStatus.REJECTED && status != ParticipantStatus.LEFT;
	}

	public boolean isGuest() {
		return userId == null;
	}

	public boolean isAccount(UUID userId) {
		return userId.equals(this.userId);
	}

	/** Whether the participant ever connected, even if only for a moment. */
	public boolean wasInRoom() {
		return joinedAt != null;
	}

	private void requireRequested(String action) {
		if (status != ParticipantStatus.REQUESTED) {
			throw new InvalidParticipantStateException(status, action);
		}
	}

	public UUID getId() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	public ParticipantRole getRole() {
		return role;
	}

	public ParticipantStatus getStatus() {
		return status;
	}

	public Instant getRequestedAt() {
		return requestedAt;
	}

	public Instant getJoinedAt() {
		return joinedAt;
	}

	public Instant getLeftAt() {
		return leftAt;
	}

}
