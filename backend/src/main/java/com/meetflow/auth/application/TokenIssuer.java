package com.meetflow.auth.application;

import java.util.UUID;

import com.meetflow.auth.domain.User;

public interface TokenIssuer {

	AccessToken issueFor(User user);

	AccessToken issueForGuest(UUID participantId);

}
