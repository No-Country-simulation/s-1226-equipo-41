package com.meetflow.meeting.api;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param scheduledAt omitted to start the meeting right away */
record CreateMeetingRequest(@NotBlank @Size(max = 120) String title, Instant scheduledAt) {
}
