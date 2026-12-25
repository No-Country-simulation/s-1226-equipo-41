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

	@Column(nullable = false, updatable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private ParticipantRole role;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ParticipantStatus status;

	@Column(nullable = false, updatable = false)
	private Instant requestedAt;

	/** Stops an approval and a rejection made at the same time from both succeeding. */
	@Version
	private Long version;

	protected Participant() {
	}

	private Participant(UUID meetingId, UUID userId, String name, ParticipantRole role, ParticipantStatus status,
			Instant now) {
		this.meetingId = meetingId;
		this.userId = userId;
		this.name = name.strip();
		this.role = role;
		this.status = status;
		this.requestedAt = now;
	}

	/** The host skips the waiting room. */
	public static Participant host(UUID meetingId, UUID userId, String name, Instant now) {
		return new Participant(meetingId, userId, name, ParticipantRole.HOST, ParticipantStatus.APPROVED, now);
	}

	public static Participant withAccount(UUID meetingId, UUID userId, String name, Instant now) {
		return new Participant(meetingId, userId, name, ParticipantRole.PARTICIPANT, ParticipantStatus.REQUESTED, now);
	}

	public static Participant guest(UUID meetingId, String name, Instant now) {
		return new Participant(meetingId, null, name, ParticipantRole.PARTICIPANT, ParticipantStatus.REQUESTED, now);
	}

	public void approve() {
		requireRequested("approved");
		this.status = ParticipantStatus.APPROVED;
	}

	public void reject() {
		requireRequested("rejected");
		this.status = ParticipantStatus.REJECTED;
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

	private void requireRequested(String action) {
		if (status != ParticipantStatus.REQUESTED) {
			throw new InvalidParticipantStateException(status, action);
		}
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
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

}
