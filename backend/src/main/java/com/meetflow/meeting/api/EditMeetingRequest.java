package com.meetflow.meeting.api;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record EditMeetingRequest(@NotBlank @Size(max = 120) String title, @NotNull Instant scheduledAt) {
}
