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

	private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");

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

	@Test
	void reconnectingKeepsTheRoleAndTheFirstEntry() {
		Participant participant = connected();

		participant.disconnect("s1", true, NOW.plusSeconds(60));
		assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.RECONNECTING);
		participant.connect("s2", NOW.plusSeconds(90));

		assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.CONNECTED);
		assertThat(participant.getJoinedAt()).isEqualTo(NOW);
		assertThat(participant.getLeftAt()).isNull();
	}

	@Test
	void whoDoesNotComeBackLeftWhenTheConnectionWasLost() {
		Participant participant = connected();

		participant.disconnect("s1", true, NOW.plusSeconds(60));
		participant.leave(NOW.plusSeconds(180));

		assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.LEFT);
		assertThat(participant.getLeftAt()).isEqualTo(NOW.plusSeconds(60));
	}

	@Test
	void theEndOfAReplacedSessionIsIgnored() {
		Participant participant = connected();

		participant.connect("s2", NOW.plusSeconds(5));
		participant.disconnect("s1", true, NOW.plusSeconds(6));

		assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.CONNECTED);
	}

	@Test
	void onlyAdmittedParticipantsConnect() {
		Participant rejected = guest();
		rejected.reject();
		Participant left = connected();
		left.disconnect("s1", false, NOW);

		for (Participant participant : new Participant[] { guest(), rejected, left }) {
			assertThatExceptionOfType(InvalidParticipantStateException.class)
				.isThrownBy(() -> participant.connect("s9", NOW));
		}
		assertThatExceptionOfType(InvalidParticipantStateException.class).isThrownBy(() -> guest().leave(NOW));
	}

	private static Participant connected() {
		Participant participant = guest();
		participant.approve();
		participant.connect("s1", NOW);
		return participant;
	}

	private static void assertCannotBeDecided(Participant participant) {
		assertThatExceptionOfType(InvalidParticipantStateException.class).isThrownBy(participant::approve);
		assertThatExceptionOfType(InvalidParticipantStateException.class).isThrownBy(participant::reject);
	}

	private static Participant guest() {
		return Participant.guest(MEETING, "Jorge", Instant.now());
	}

}
