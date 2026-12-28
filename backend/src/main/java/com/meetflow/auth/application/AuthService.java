package com.meetflow.auth.application;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.meetflow.auth.domain.EmailAlreadyRegisteredException;
import com.meetflow.auth.domain.InvalidCredentialsException;
import com.meetflow.auth.domain.User;
import com.meetflow.auth.domain.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final TokenIssuer tokenIssuer;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenIssuer tokenIssuer) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.tokenIssuer = tokenIssuer;
	}

	// Not transactional on purpose: save() must commit here for the unique constraint to be caught below
	public AuthSession register(String name, String email, String password) {
		if (users.existsByEmail(User.normalizeEmail(email))) {
			throw new EmailAlreadyRegisteredException();
		}
		User user = new User(name, email, passwordEncoder.encode(password), Instant.now());
		try {
			return openSession(users.save(user));
		}
		catch (DataIntegrityViolationException ex) {
			// Two simultaneous registrations with the same email: the database decides
			throw new EmailAlreadyRegisteredException();
		}
	}

	public AuthSession login(String email, String password) {
		return users.findByEmail(User.normalizeEmail(email))
			.filter(user -> passwordEncoder.matches(password, user.getPasswordHash()))
			.map(this::openSession)
			.orElseThrow(InvalidCredentialsException::new);
	}

	public Optional<User> findUser(UUID id) {
		return users.findById(id);
	}

	private AuthSession openSession(User user) {
		return new AuthSession(user, tokenIssuer.issueFor(user));
	}

}
