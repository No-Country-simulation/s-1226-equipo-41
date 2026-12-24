package com.meetflow.auth.application;

import com.meetflow.auth.domain.User;

public record AuthSession(User user, AccessToken token) {
}
