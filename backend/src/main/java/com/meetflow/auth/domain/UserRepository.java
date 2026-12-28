package com.meetflow.auth.domain;

import java.util.Optional;
import java.util.UUID;

/** Emails are expected in the form returned by {@link User#normalizeEmail(String)}. */
public interface UserRepository {

	User save(User user);

	Optional<User> findById(UUID id);

	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);

}
