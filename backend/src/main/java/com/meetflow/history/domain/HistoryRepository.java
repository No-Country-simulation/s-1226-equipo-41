package com.meetflow.history.domain;

import java.util.List;
import java.util.UUID;

public interface HistoryRepository {

	/** Ended meetings that the account hosted or entered, latest first. */
	List<PastMeeting> findByAccount(UUID userId);

}
