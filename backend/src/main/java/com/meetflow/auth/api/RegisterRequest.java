package com.meetflow.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record RegisterRequest(
		@NotBlank @Size(max = 80) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@NotNull @Size(min = 8) @MaxBytes(72) String password) {
}
