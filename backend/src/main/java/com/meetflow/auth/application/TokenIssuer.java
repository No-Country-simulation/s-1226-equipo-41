package com.meetflow.auth.application;

import com.meetflow.auth.domain.User;

public interface TokenIssuer {

	AccessToken issueFor(User user);

}
