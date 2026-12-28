package com.meetflow.livekit.infra;

import java.io.IOException;
import java.time.Duration;
import java.util.UUID;

import com.meetflow.livekit.domain.MediaAccess;
import com.meetflow.livekit.domain.MediaServerException;
import com.meetflow.livekit.domain.MediaServerGateway;
import com.meetflow.shared.config.MeetFlowProperties;
import io.livekit.server.AccessToken;
import io.livekit.server.CanPublish;
import io.livekit.server.CanPublishData;
import io.livekit.server.CanSubscribe;
import io.livekit.server.RoomJoin;
import io.livekit.server.RoomName;
import io.livekit.server.RoomServiceClient;
import livekit.LivekitRoom.RoomConfiguration;
import retrofit2.Call;
import retrofit2.Response;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class LiveKitGateway implements MediaServerGateway {

	/** Only covers the moment of connecting: LiveKit renews the token of whoever is already in the room. */
	private static final Duration TOKEN_TTL = Duration.ofMinutes(5);

	private final RoomServiceClient rooms;
	private final LiveKitProperties properties;
	private final MeetFlowProperties meetFlowProperties;

	LiveKitGateway(RoomServiceClient rooms, LiveKitProperties properties, MeetFlowProperties meetFlowProperties) {
		this.rooms = rooms;
		this.properties = properties;
		this.meetFlowProperties = meetFlowProperties;
	}

	@Override
	public MediaAccess issueAccess(UUID meetingId, UUID participantId, String name, String role) {
		AccessToken token = new AccessToken(properties.apiKey(), properties.apiSecret());
		token.setTtl(TOKEN_TTL.toMillis());
		token.setIdentity(participantId.toString());
		token.setName(name);
		token.getAttributes().put("role", role);
		// Chat goes through the backend, so nobody sends data straight to the room
		token.addGrants(new RoomJoin(true), new RoomName(meetingId.toString()), new CanPublish(true),
				new CanSubscribe(true), new CanPublishData(false));
		token.setRoomConfiguration(roomConfiguration());
		return new MediaAccess(properties.url(), token.toJwt());
	}

	@Override
	public void removeParticipant(UUID meetingId, UUID participantId) {
		execute("remove participant", rooms.removeParticipant(meetingId.toString(), participantId.toString()));
	}

	@Override
	public void closeRoom(UUID meetingId) {
		execute("close room", rooms.deleteRoom(meetingId.toString()));
	}

	/**
	 * LiveKit creates the room when the first person connects, with these settings. By default an empty room
	 * closes after 20 seconds, which would end the meeting of a host who loses the connection while alone.
	 */
	private RoomConfiguration roomConfiguration() {
		return RoomConfiguration.newBuilder()
			.setDepartureTimeout((int) meetFlowProperties.reconnectGrace().toSeconds())
			.build();
	}

	private static void execute(String action, Call<Void> call) {
		try {
			Response<Void> response = call.execute();
			if (!response.isSuccessful() && response.code() != HttpStatus.NOT_FOUND.value()) {
				throw new MediaServerException("LiveKit could not %s: HTTP %d".formatted(action, response.code()));
			}
		}
		catch (IOException ex) {
			throw new MediaServerException("LiveKit could not %s".formatted(action), ex);
		}
	}

}
