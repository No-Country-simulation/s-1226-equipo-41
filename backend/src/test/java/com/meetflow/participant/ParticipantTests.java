package com.meetflow.participant;

import java.time.Instant;
import java.util.UUID;

import com.meetflow.participant.domain.InvalidParticipantStateException;
import com.meetflow.participant.domain.Participant;
import com.meetflow.participant.domain.ParticipantRole;
import com.meetflow.participant.domain.ParticipantStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ParticipantTests {

	private static final UUID MEETING = UUID.randomUUID();

	@Test
	void aRequestIsDecidedOnlyOnce() {
		Participant approved = guest();
		approved.approve();
		assertThat(approved.getStatus()).isEqualTo(ParticipantStatus.APPROVED);
		assertThat(approved.isActive()).isTrue();
		assertCannotBeDecided(approved);

		Participant rejected = guest();
		rejected.reject();
		assertThat(rejected.getStatus()).isEqualTo(ParticipantStatus.REJECTED);
		assertThat(rejected.isActive()).isFalse();
		assertCannotBeDecided(rejected);
	}

	@Test
	void theHostSkipsTheWaitingRoom() {
		Participant host = Participant.host(MEETING, UUID.randomUUID(), "Ana", Instant.now());

		assertThat(host.getRole()).isEqualTo(ParticipantRole.HOST);
		assertThat(host.getStatus()).isEqualTo(ParticipantStatus.APPROVED);
		assertCannotBeDecided(host);
	}

	private static void assertCannotBeDecided(Participant participant) {
		assertThatExceptionOfType(InvalidParticipantStateException.class).isThrownBy(participant::approve);
		assertThatExceptionOfType(InvalidParticipantStateException.class).isThrownBy(participant::reject);
	}

	private static Participant guest() {
		return Participant.guest(MEETING, "Jorge", Instant.now());
	}

}
