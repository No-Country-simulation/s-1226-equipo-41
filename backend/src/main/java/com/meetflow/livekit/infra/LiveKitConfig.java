package com.meetflow.livekit.infra;

import java.time.Duration;

import io.livekit.server.RoomServiceClient;
import io.livekit.server.WebhookReceiver;
import okhttp3.OkHttpClient;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class LiveKitConfig {

	private static final Duration CALL_TIMEOUT = Duration.ofSeconds(5);

	@Bean
	RoomServiceClient roomServiceClient(LiveKitProperties properties) {
		return RoomServiceClient.createClient(properties.url(), properties.apiKey(), properties.apiSecret(),
				() -> new OkHttpClient.Builder().callTimeout(CALL_TIMEOUT).build());
	}

	@Bean
	WebhookReceiver webhookReceiver(LiveKitProperties properties) {
		return new WebhookReceiver(properties.apiKey(), properties.apiSecret());
	}

}
