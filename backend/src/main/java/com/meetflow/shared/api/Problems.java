package com.meetflow.shared.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Error responses (RFC 9457) with a stable {@code code} that clients can map to their own messages. */
public final class Problems {

	private Problems() {
	}

	public static ProblemDetail of(HttpStatus status, String code, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setProperty("code", code);
		return problem;
	}

}
