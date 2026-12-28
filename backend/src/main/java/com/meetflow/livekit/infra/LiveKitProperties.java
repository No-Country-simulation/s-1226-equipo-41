package com.meetflow.livekit.infra;

import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** @param url WebSocket address; browsers and the backend both use it */
@Validated
@ConfigurationProperties("livekit")
record LiveKitProperties(@NotBlank String url, @NotBlank String apiKey, @NotBlank String apiSecret) {
}
