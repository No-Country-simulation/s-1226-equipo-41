package com.meetflow.meeting.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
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

@Entity
@Table(name = "meetings")
public class Meeting {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, updatable = false, unique = true)
	private String code;

	@Column(nullable = false, updatable = false)
	private UUID hostId;

	@Column(nullable = false)
	private String title;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private MeetingStatus status;

	private Instant scheduledAt;

	private Instant startedAt;

	private Instant endedAt;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	/** Stops two simultaneous transitions, such as open and cancel, from both succeeding. */
	@Version
	private Long version;

	protected Meeting() {
	}

	/** @param scheduledAt null when the host starts the meeting right away */
	public Meeting(String code, UUID hostId, String title, Instant scheduledAt, Instant now) {
		this.code = code;
		this.hostId = hostId;
		this.title = title.strip();
		this.status = MeetingStatus.SCHEDULED;
		this.createdAt = now;
		if (scheduledAt != null) {
			reschedule(scheduledAt, now);
		}
	}

	public void edit(String title, Instant scheduledAt, Instant now) {
		require(status == MeetingStatus.SCHEDULED, "edited");
		reschedule(scheduledAt, now);
		this.title = title.strip();
	}

	public void open() {
		require(status == MeetingStatus.SCHEDULED, "opened");
		this.status = MeetingStatus.WAITING;
	}

	public void start(Instant now) {
		require(status == MeetingStatus.WAITING, "started");
		this.status = MeetingStatus.LIVE;
		this.startedAt = now;
	}

	public void end(Instant now) {
		require(status == MeetingStatus.LIVE, "ended");
		this.status = MeetingStatus.ENDED;
		this.endedAt = now;
	}

	public void cancel() {
		require(status == MeetingStatus.SCHEDULED || status == MeetingStatus.WAITING, "cancelled");
		this.status = MeetingStatus.CANCELLED;
	}

	/** People only enter, or ask to enter, while the room is open. */
	public void requireOpenRoom() {
		require(isRoomOpen(), "joined");
	}

	public boolean isRoomOpen() {
		return status == MeetingStatus.WAITING || status == MeetingStatus.LIVE;
	}

	public boolean isHostedBy(UUID userId) {
		return hostId.equals(userId);
	}

	private void reschedule(Instant newDate, Instant now) {
		Instant date = newDate.truncatedTo(ChronoUnit.SECONDS);
		// An overdue meeting can still be renamed without moving its date
		if (!date.equals(scheduledAt) && !date.isAfter(now)) {
			throw new ScheduledInThePastException();
		}
		this.scheduledAt = date;
	}

	private void require(boolean allowed, String action) {
		if (!allowed) {
			throw new InvalidMeetingStateException(status, action);
		}
	}

	public UUID getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getTitle() {
		return title;
	}

	public MeetingStatus getStatus() {
		return status;
	}

	public Instant getScheduledAt() {
		return scheduledAt;
	}

	public Instant getStartedAt() {
		return startedAt;
	}

	public Instant getEndedAt() {
		return endedAt;
	}

}
