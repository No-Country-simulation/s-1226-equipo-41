package com.meetflow.meeting.domain;

import java.security.SecureRandom;
import java.util.Locale;

/** Short code that forms the invitation link and can also be typed by hand. */
public final class MeetingCode {

	private static final int LENGTH = 6;

	/** Without 0, 1, i, l and o, which are easy to confuse when read aloud or typed. */
	private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";

	private static final SecureRandom RANDOM = new SecureRandom();

	private MeetingCode() {
	}

	public static String random() {
		return RANDOM.ints(LENGTH, 0, ALPHABET.length())
			.map(ALPHABET::charAt)
			.collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
			.toString();
	}

	public static String normalize(String code) {
		return code.strip().toLowerCase(Locale.ROOT);
	}

}
