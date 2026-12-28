package com.meetflow.shared.config;

import java.time.Duration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** @param jwtSecret HS256 key; it needs at least 256 bits (32 characters) */
@Validated
@ConfigurationProperties("meetflow")
public record MeetFlowProperties(
		@NotNull @Size(min = 32) String jwtSecret,
		@NotNull Duration jwtTtl,
		@NotBlank String frontendUrl) {
}
