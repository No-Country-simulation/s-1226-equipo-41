package com.meetflow.participant.application;

import java.util.concurrent.TimeUnit;

import org.springframework.context.annotation.Configuration;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
class ReconnectionScheduler {

	private final RoomPresenceService presence;

	ReconnectionScheduler(RoomPresenceService presence) {
		this.presence = presence;
	}

	@Scheduled(fixedDelay = 15, timeUnit = TimeUnit.SECONDS)
	void expireReconnections() {
		try {
			presence.expireReconnections();
		}
		catch (OptimisticLockingFailureException ex) {
			// Someone came back at the last moment; the next run takes care of the rest
		}
	}

}
