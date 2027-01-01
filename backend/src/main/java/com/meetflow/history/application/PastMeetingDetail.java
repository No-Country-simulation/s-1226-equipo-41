package com.meetflow.history.application;

import java.util.List;

import com.meetflow.meeting.domain.Meeting;
import com.meetflow.participant.domain.Participant;

/** @param participants who entered the room, in order of arrival, and then who was rejected */
public record PastMeetingDetail(Meeting meeting, List<Participant> participants) {
}
