package com.meetflow.participant.api;

import com.meetflow.livekit.domain.MediaAccess;

record MediaTokenResponse(String url, String token) {

	static MediaTokenResponse from(MediaAccess access) {
		return new MediaTokenResponse(access.url(), access.token());
	}

}
