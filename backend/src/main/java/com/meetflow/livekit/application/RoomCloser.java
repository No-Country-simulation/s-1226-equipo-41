package com.meetflow.livekit.application;

import com.meetflow.livekit.domain.MediaServerException;
import com.meetflow.livekit.domain.MediaServerGateway;
import com.meetflow.meeting.domain.MeetingClosed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class RoomCloser {

	private static final Logger log = LoggerFactory.getLogger(RoomCloser.class);

	private final MediaServerGateway mediaServer;

	RoomCloser(MediaServerGateway mediaServer) {
		this.mediaServer = mediaServer;
	}

	/** Runs after the commit: the meeting is over even if LiveKit does not answer. */
	@TransactionalEventListener
	void on(MeetingClosed event) {
		try {
			mediaServer.closeRoom(event.meetingId());
		}
		catch (MediaServerException ex) {
			log.error("The room of meeting {} is still open", event.meetingId(), ex);
		}
	}

}
