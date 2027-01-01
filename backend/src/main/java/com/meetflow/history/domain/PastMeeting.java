package com.meetflow.history.domain;

import com.meetflow.meeting.domain.Meeting;

/** @param participantCount people who entered the room; an account that left and came back counts once */
public record PastMeeting(Meeting meeting, long participantCount) {
}
