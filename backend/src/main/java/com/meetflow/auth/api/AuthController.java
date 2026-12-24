package com.meetflow.auth.api;

import java.util.UUID;

import com.meetflow.auth.application.AuthService;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

	private final AuthService authService;

	AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	AuthResponse register(@Valid @RequestBody RegisterRequest request) {
		return AuthResponse.from(authService.register(request.name(), request.email(), request.password()));
	}

	@PostMapping("/login")
	AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return AuthResponse.from(authService.login(request.email(), request.password()));
	}

	@GetMapping("/me")
	ResponseEntity<UserResponse> me(@AuthenticationPrincipal Jwt jwt) {
		// A valid token can outlive its account; 401 tells the client to log in again
		return authService.findUser(UUID.fromString(jwt.getSubject()))
			.map(user -> ResponseEntity.ok(UserResponse.from(user)))
			.orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
	}

}
