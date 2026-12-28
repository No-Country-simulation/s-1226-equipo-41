package com.meetflow.auth.api;

import java.util.UUID;

import com.meetflow.auth.domain.User;

record UserResponse(UUID id, String name, String email) {

	static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getName(), user.getEmail());
	}

}
